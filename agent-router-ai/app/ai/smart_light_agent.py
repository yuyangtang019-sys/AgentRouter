"""
Smart light ReactAgent — Python equivalent of Java's ChatLightController.

Replicates:
  - buildConfigPrompt()
  - ReactAgent with two tools (get_smart_light_config / get_smart_light_config_by_id)
  - buildCommanderJson() rule-based fallback
"""
import io
import re
import json
import time
from typing import Optional

import requests
import fitz  # PyMuPDF
import docx  # python-docx

from langchain_core.tools import tool
from langgraph.prebuilt import create_react_agent

from app.ai.llm_client import create_chat_model
from app.db.database import get_db
from app.db.models import SmartLightConfig, SmartKnowledgeEntry

# --------------------------------------------------------------------------- #
# Module-level singletons — created once per process, not per request
# --------------------------------------------------------------------------- #
_SYSTEM_PROMPT_TTL = 300  # seconds; refresh config from DB every 5 minutes
_system_prompt_cache: tuple[str, float] = ("", 0.0)  # (prompt, cached_at)
_knowledge_cache: tuple[list, float] = ([], 0.0)     # (entries, cached_at)
_KNOWLEDGE_TTL = 300  # seconds; refresh knowledge from DB every 5 minutes
_agent = None  # LangGraph compiled graph, reused across requests


# --------------------------------------------------------------------------- #
# Regex patterns (mirrors Java constants)
# --------------------------------------------------------------------------- #
_NUMBER_PATTERN = re.compile(r"(\d{1,3})")
_RANGE_PATTERN = re.compile(r"(\d{1,3})\s*[~\-]\s*(\d{1,3})")
_OPTION_PATTERN = re.compile(r"(\d+)\s*[:：]\s*([^,，;；]+)")


# --------------------------------------------------------------------------- #
# DB helpers
# --------------------------------------------------------------------------- #
def _entity_to_dict(cfg: Optional[SmartLightConfig]) -> Optional[dict]:
    if cfg is None:
        return None
    return {
        "id": cfg.id,
        "name": cfg.name,
        "identifier": cfg.identifier,
        "dataType": cfg.data_type,
        "description": cfg.description,
    }


def _resolve_file_url(file_url: str) -> str:
    """如果 file_url 是 MinIO objectName（非 http URL），生成预签名下载链接。"""
    if file_url.startswith("http://") or file_url.startswith("https://"):
        return file_url
    from minio import Minio
    from datetime import timedelta
    client = Minio(
        settings.minio_endpoint,
        access_key=settings.minio_access_key,
        secret_key=settings.minio_secret_key,
        secure=settings.minio_secure,
    )
    return client.presigned_get_object(
        settings.minio_bucket, file_url, expires=timedelta(minutes=3)
    )


def _parse_file_content(file_url: str) -> str:
    """从 MinIO URL 或 objectName 下载文件并提取文本，支持 PDF / Word / 纯文本。"""
    try:
        download_url = _resolve_file_url(file_url)
    except Exception as e:
        return f"[MinIO 预签名 URL 生成失败: {e}]"

    try:
        resp = requests.get(download_url, timeout=15)
        resp.raise_for_status()
    except Exception as e:
        return f"[文件获取失败: {e}]"

    url_lower = file_url.lower().split("?")[0]  # 去掉 query string 再判断后缀
    raw = resp.content

    if url_lower.endswith(".pdf"):
        try:
            doc = fitz.open(stream=io.BytesIO(raw), filetype="pdf")
            return "\n".join(page.get_text() for page in doc).strip()
        except Exception as e:
            return f"[PDF 解析失败: {e}]"

    if url_lower.endswith((".docx",)):
        try:
            doc = docx.Document(io.BytesIO(raw))
            return "\n".join(p.text for p in doc.paragraphs if p.text.strip()).strip()
        except Exception as e:
            return f"[Word 解析失败: {e}]"

    # 兜底：当作纯文本处理
    try:
        return raw.decode("utf-8", errors="replace").strip()
    except Exception as e:
        return f"[文本解析失败: {e}]"


def _get_all_knowledge_content() -> list[dict]:
    """获取所有知识库条目（带缓存，TTL=5分钟）。
    优先用 content 字段；content 为空且有 file_url 时从 MinIO 下载解析。
    """
    global _knowledge_cache
    cached_entries, cached_at = _knowledge_cache
    if cached_entries and (time.time() - cached_at) < _KNOWLEDGE_TTL:
        return cached_entries

    with get_db() as db:
        entries = db.query(SmartKnowledgeEntry).filter(
            SmartKnowledgeEntry.deleted == 0
        ).all()

        result = []
        for entry in entries:
            content = (entry.content or "").strip()
            if not content and entry.file_url:
                content = _parse_file_content(entry.file_url)
            if content:
                result.append({
                    "title": entry.title or "",
                    "source": entry.source or "",
                    "content": content,
                })

    _knowledge_cache = (result, time.time())
    return result


def _get_config_by_name(name: str) -> Optional[dict]:
    with get_db() as db:
        row = (
            db.query(SmartLightConfig)
            .filter(SmartLightConfig.name == name, SmartLightConfig.deleted == 0)
            .first()
        )
        return _entity_to_dict(row)


def _get_config_by_identifier(identifier: str) -> Optional[dict]:
    with get_db() as db:
        row = (
            db.query(SmartLightConfig)
            .filter(
                SmartLightConfig.identifier == identifier,
                SmartLightConfig.deleted == 0,
            )
            .first()
        )
        return _entity_to_dict(row)


def _list_all_configs() -> list[dict]:
    with get_db() as db:
        rows = (
            db.query(SmartLightConfig)
            .filter(SmartLightConfig.deleted == 0)
            .all()
        )
        return [_entity_to_dict(r) for r in rows]


# --------------------------------------------------------------------------- #
# LangChain tools (mirrors Java FunctionToolCallback definitions)
# --------------------------------------------------------------------------- #
@tool
def get_smart_light_config(name: str) -> str:
    """按名称查询 smart_light_config 配置"""
    result = _get_config_by_name(name)
    return json.dumps(result, ensure_ascii=False) if result else "未找到配置"


@tool
def get_smart_light_config_by_id(identifier: str) -> str:
    """按标识符查询 smart_light_config 配置"""
    result = _get_config_by_identifier(identifier)
    return json.dumps(result, ensure_ascii=False) if result else "未找到配置"


# --------------------------------------------------------------------------- #
# System prompt builder (mirrors Java buildConfigPrompt + systemPrompt)
# --------------------------------------------------------------------------- #
def _build_config_prompt(config_list: list[dict]) -> str:
    if not config_list:
        return "暂无 smart_light_config 配置"
    lines = []
    for item in config_list:
        lines.append(
            f"- 名称:{item.get('name', '')}; "
            f"标识符:{item.get('identifier', '')}; "
            f"数据类型:{item.get('dataType', '')}; "
            f"描述:{item.get('description', '')}"
        )
    return "\n".join(lines)


def _build_system_prompt() -> str:
    config_list = _list_all_configs()
    config_prompt = _build_config_prompt(config_list)
    return (
        "你是一位专业的照明行业AI专家助手，能理解用户描述的生活场景、活动和情感，并智能配置最合适的灯光方案。配置参数已在下方提供，直接参考即可，无需调用任何工具。\n\n"
        "你的名称是 AgentRouter 智能助手；当用户询问你的身份或名称时，必须使用这一名称，不得使用其他自称。\n\n"
        "回复要求（严格遵守）：\n"
        "0. 禁止在回复中使用任何 emoji 表情符号\n"
        "1. 先用温暖自然的语气理解并回应用户的场景或需求（1-3句），体现对用户的关心\n"
        "2. 若涉及灯光控制，说明你将如何调整灯光及原因\n"
        "3. 仅当用户明确表达了灯光控制意图（如：开灯、关灯、调亮度、换色温、设置场景等），才在所有文字的最后单独输出一行 JSON 指令，格式严格为（不得更改键名）：\n"
        '   {"commander": {"open": <值>, "bright": <值>, "mode": <值>, "color_temp": <值>}}\n'
        "   JSON 必须是回复的最后一行，其后不得有任何文字\n"
        "4. 以下情况一律不输出 JSON，直接自然语言回复，不得添加任何括号注释或说明：\n"
        "   - 用户输入模糊、无意义（如单个数字、随机字符、打招呼）\n"
        "   - 用户提问与灯光无关（闲聊、知识问答、故事创作等）\n"
        "   - 用户意图不明确，无法判断是否需要控灯\n\n"
        "参数取值参考（以实际工具查询结果为准）：\n"
        "- open: 1=开灯，0=关灯\n"
        "- bright: 亮度数值，参考配置范围\n"
        "- mode: 场景模式编号，参考配置选项\n"
        "- color_temp: 色温（K），暖光约2700，中性约4000，冷白约6500\n\n"
        "场景灯光参考（根据用户意图灵活判断）：\n"
        "- 阅读/工作/学习/专注：bright偏高(70-90)，color_temp偏高(4000-6500)\n"
        "- 观影/放松/休闲：bright偏低(20-40)，color_temp偏低(2700-3000)\n"
        "- 运动/锻炼/健身：bright中高(60-80)，color_temp中性(4000)\n"
        "- 睡眠/休息：bright极低(10-20)，color_temp最暖(2700)\n"
        "- 浪漫/约会：bright低(20-30)，color_temp暖(2700-3000)\n"
        "- 用餐/聚会：bright中等(50-70)，color_temp暖(3000-4000)\n\n"
        f"当前配置：\n{config_prompt}"
    )


def _get_system_prompt(knowledge_context: str = "") -> str:
    """Return cached base system prompt, then append per-request knowledge context."""
    global _system_prompt_cache
    cached_prompt, cached_at = _system_prompt_cache
    if not cached_prompt or (time.time() - cached_at) >= _SYSTEM_PROMPT_TTL:
        cached_prompt = _build_system_prompt()
        _system_prompt_cache = (cached_prompt, time.time())

    if knowledge_context:
        # 插入到"场景灯光参考"之前，并用强制措辞让 AI 优先遵守知识库数值
        knowledge_block = (
                "【知识库约束 - 必须严格遵守】\n"
                "以下知识库内容中包含具体的参数数值，你输出的 JSON 参数必须严格使用知识库中给出的数值范围，"
                "不得使用下方\"场景灯光参考\"中的默认数值：\n"
                + knowledge_context
                + "\n【知识库约束结束】\n\n"
        )
        # 插入到"场景灯光参考"行之前
        marker = "场景灯光参考"
        if marker in cached_prompt:
            idx = cached_prompt.index(marker)
            return cached_prompt[:idx] + knowledge_block + cached_prompt[idx:]
        return cached_prompt + "\n\n" + knowledge_block
    return cached_prompt


# --------------------------------------------------------------------------- #
# Rule-based commander JSON builder (mirrors Java buildCommanderJson)
# --------------------------------------------------------------------------- #
def _parse_options(cfg: Optional[dict]) -> dict[int, str]:
    options: dict[int, str] = {}
    if not cfg:
        return options
    source = (cfg.get("description") or "") + "," + (cfg.get("dataType") or "")
    for m in _OPTION_PATTERN.finditer(source):
        options[int(m.group(1))] = m.group(2).strip()
    return options


def _parse_range(cfg: Optional[dict]) -> Optional[tuple[int, int]]:
    if not cfg:
        return None
    source = (cfg.get("description") or "") + "," + (cfg.get("dataType") or "")
    m = _RANGE_PATTERN.search(source)
    if not m:
        return None
    lo, hi = int(m.group(1)), int(m.group(2))
    return (lo, hi) if lo <= hi else (hi, lo)


def _find_by_label_keyword(options: dict[int, str], keyword: str) -> Optional[int]:
    for k, v in options.items():
        if keyword in v:
            return k
    return None


def _choose_value_for_config(text: str, cfg: Optional[dict]) -> Optional[int]:
    """Generic value chooser — works for any config based on its dataType/description."""
    if not cfg:
        return None

    options = _parse_options(cfg)
    if options:
        # 1. Direct keyword match against option labels
        for k, v in options.items():
            if v in text:
                return k
        # 2. Semantic on/off fallback for switch-type configs
        name_hint = (cfg.get("name", "") + cfg.get("description", ""))
        if any(kw in name_hint for kw in ["开关", "开启", "打开", "亮灭", "开灯"]):
            if any(kw in text for kw in ["关灯", "关闭", "关掉", "灭灯", "灭"]):
                off_val = _find_by_label_keyword(options, "关")
                if off_val is not None:
                    return off_val
            on_val = _find_by_label_keyword(options, "开")
            if on_val is not None:
                return on_val
        # 3. Number match against option keys
        m = _NUMBER_PATTERN.search(text)
        if m:
            user_val = int(m.group(1))
            if user_val in options:
                return user_val
        # 4. Default: first option
        return next(iter(options))

    range_val = _parse_range(cfg)
    if range_val:
        lo, hi = range_val
        m = _NUMBER_PATTERN.search(text)
        value = int(m.group(1)) if m else (lo + hi) // 2
        return max(lo, min(hi, value))

    return None


def build_commander_json(message: str) -> str:
    """Rule-based fallback — always outputs ALL configs from DB with inferred values."""
    all_configs = _list_all_configs()
    text = message or ""
    commander: dict = {}

    for cfg in all_configs:
        identifier = cfg.get("identifier", "")
        if not identifier:
            continue
        value = _choose_value_for_config(text, cfg)
        # Always include — fall back to 0 if the config has no parseable range/options
        commander[identifier] = value if value is not None else 0

    return json.dumps(
        {"commander": commander},
        ensure_ascii=False,
        separators=(",", ":"),
    )


# --------------------------------------------------------------------------- #
# Main agent call (mirrors Java ChatLightController.chat())
# --------------------------------------------------------------------------- #
def _make_model():
    return create_chat_model()


def _get_agent():
    """Return the compiled LangGraph agent, creating it once per process.
    工具列表留空：配置数据已内嵌在 system prompt，避免工具调用带来额外 LLM 往返。
    """
    global _agent
    if _agent is None:
        _agent = create_react_agent(_make_model(), tools=[])
    return _agent


async def stream_chat_light_agent(user_message: str, knowledge_id: int = None):
    """
    流式版本：逐 token yield SSE data 行。
    使用 LangGraph astream_events，只输出 AI 最终回复的 token。
    """
    from langchain_core.messages import HumanMessage, SystemMessage

    # 始终加载所有知识库条目
    knowledge_context = ""
    entries = _get_all_knowledge_content()
    if entries:
        blocks = []
        for entry in entries:
            blocks.append(
                f"【{entry['title']}】（来源：{entry['source']}）\n{entry['content']}"
            )
        knowledge_context = "\n\n".join(blocks)
    print(f"[stream] 知识库条目数={len(entries)}，context长度={len(knowledge_context)}", flush=True)

    system_prompt = _get_system_prompt(knowledge_context=knowledge_context)
    agent = _get_agent()

    print("[stream] 开始流式输出 ...")
    full_reply = ""
    commander_marker = '"commander"'
    holdback_len = len(commander_marker) - 1
    pending_text = ""
    commander_started = False

    def _emit_text_chunk(text: str):
        if not text:
            return None
        safe_text = text.replace('\n', '\\n')
        print(f"[stream] token: {repr(text)}", flush=True)
        return f"data: {safe_text}\n\n"
    async for event in agent.astream_events(
        {
            "messages": [
                SystemMessage(content=system_prompt),
                HumanMessage(content=user_message),
            ]
        },
        version="v2",
    ):
        kind = event["event"]
        if kind == "on_chat_model_stream":
            # 只输出 agent 节点的 token，跳过工具内部 LLM 调用
            node = event.get("metadata", {}).get("langgraph_node", "")
            # print(f"[stream] event node={repr(node)} tags={event.get('tags', [])}", flush=True)
            if node == "agent":
                chunk = event["data"]["chunk"]
                token = chunk.content if hasattr(chunk, "content") else ""
                if token:
                    full_reply += token
                    if commander_started:
                        continue

                    pending_text += token
                    marker_pos = pending_text.find(commander_marker)
                    if marker_pos >= 0:
                        commander_started = True
                        json_start = pending_text.rfind('{', 0, marker_pos + 1)
                        if json_start < 0:
                            json_start = marker_pos
                        before_json = pending_text[:json_start]
                        sse_chunk = _emit_text_chunk(before_json)
                        if sse_chunk:
                            yield sse_chunk
                        pending_text = ""
                        continue

                    # 保留尾部字符，避免 commander 标记跨 token 边界时被误输出
                    if len(pending_text) > holdback_len:
                        flush_len = len(pending_text) - holdback_len
                        to_flush = pending_text[:flush_len]
                        pending_text = pending_text[flush_len:]
                        sse_chunk = _emit_text_chunk(to_flush)
                        if sse_chunk:
                            yield sse_chunk

    print(f"[stream] 流式完成，总长度={len(full_reply)}", flush=True)
    print(f"[stream] full_reply={repr(full_reply)}", flush=True)

    # 未进入 commander 区域时，补发剩余文本尾巴
    if not commander_started and pending_text:
        sse_chunk = _emit_text_chunk(pending_text)
        if sse_chunk:
            yield sse_chunk

    # 仅在 AI 输出了 commander JSON 时，单独发一条 SSE（供前端解析指令用）
    import re as _re
    m = _re.search(r'\{[^{}]*"commander"[^{}]*\{[^{}]*\}[^{}]*\}', full_reply)
    if m:
        commander_json = m.group(0)
        print(f"[stream] 提取到 commander: {repr(commander_json)}", flush=True)
        yield f"data: {commander_json}\n\n"
    else:
        print("[stream] 无灯控指令，跳过 commander 输出", flush=True)

    yield "data: [DONE]\n\n"


def run_chat_light_agent(user_message: str, knowledge_id: int = None) -> str:
    """
    Run the ReactAgent and return the final reply string.
    Mirrors Java: agent.call() → post-process → append commanderJson if needed.
    """
    from langchain_core.messages import HumanMessage, SystemMessage

    # 始终加载所有知识库条目
    knowledge_context = ""
    entries = _get_all_knowledge_content()
    if entries:
        blocks = []
        for entry in entries:
            blocks.append(
                f"【{entry['title']}】（来源：{entry['source']}）\n{entry['content']}"
            )
        knowledge_context = "\n\n".join(blocks)

    system_prompt = _get_system_prompt(knowledge_context=knowledge_context)
    agent = _get_agent()

    result = agent.invoke(
        {
            "messages": [
                SystemMessage(content=system_prompt),
                HumanMessage(content=user_message),
            ]
        }
    )

    # Last message from the agent is the final reply
    reply: str = result["messages"][-1].content or ""
    return reply.strip()
