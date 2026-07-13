from fastapi import APIRouter
from app.schemas.common import R
from app.db.models import SmartKnowledgeEntry
from app.db.database import get_db
from app.ai.smart_light_agent import _parse_file_content
from app.ai.llm_client import create_chat_model, current_raw_settings, public_llm_error_message, resolve_llm_config

router = APIRouter(prefix="/api/knowledge-base", tags=["Knowledge Base"])

# 摘要用的 prompt，引导大模型输出简洁结构化内容
_SUMMARIZE_PROMPT = (
    "请阅读以下文档内容，提取其中关键的信息和规则，"
    "用简洁的中文结构化输出，控制在800字以内。\n"
    "重点关注：数值范围、适用场景、具体规则等可直接使用的信息。\n\n"
    "文档内容：\n{text}"
)


def _public_llm_error(exc: Exception) -> str:
    try:
        config = resolve_llm_config(current_raw_settings())
    except Exception:
        config = None
    return public_llm_error_message(exc, config)


def _summarize_with_llm(raw_text: str) -> str:
    """调用大模型对原始文本做摘要/结构化。"""
    # 限制输入长度，避免超出模型 context window
    truncated = raw_text[:12000]
    prompt = _SUMMARIZE_PROMPT.format(text=truncated)
    llm = create_chat_model(temperature=0.3, max_tokens=1000)
    result = llm.invoke(prompt)
    return result.content.strip()


@router.post("/parse/{entry_id}", response_model=R[str])
def parse_knowledge_entry(entry_id: int) -> R[str]:
    """
    POST /api/knowledge-base/parse/{entry_id}
    Java 上传文件后主动调用：下载文件 → 解析 → 大模型摘要 → 存回 content 字段。
    """
    with get_db() as db:
        entry = db.query(SmartKnowledgeEntry).filter(
            SmartKnowledgeEntry.id == entry_id,
            SmartKnowledgeEntry.deleted == 0
        ).first()

        if not entry:
            return R.fail(f"知识条目 {entry_id} 不存在")

        if not entry.file_url:
            return R.fail("该条目没有关联文件")

        if entry.content and entry.content.strip():
            return R.ok("content 已有内容，跳过解析")

        # 1. 下载并解析文件
        raw_text = _parse_file_content(entry.file_url)
        if raw_text.startswith("["):  # 解析失败时返回的错误信息
            return R.fail(raw_text)

        # 2. 大模型摘要
        try:
            summary = _summarize_with_llm(raw_text)
        except Exception as e:
            return R.fail(_public_llm_error(e))

        # 3. 存回 content 字段（截断到 5000 字符）
        entry.content = summary[:5000]
        db.commit()

        return R.ok(f"解析完成，已提取 {len(summary)} 字")


@router.post("/parse-all", response_model=R[str])
def parse_all_knowledge_entries() -> R[str]:
    """
    POST /api/knowledge-base/parse-all
    批量解析所有有文件但 content 为空的知识条目。
    """
    with get_db() as db:
        entries = db.query(SmartKnowledgeEntry).filter(
            SmartKnowledgeEntry.deleted == 0,
            SmartKnowledgeEntry.file_url.isnot(None),
            SmartKnowledgeEntry.file_url != "",
        ).all()

        success, skipped, failed = [], [], []

        for entry in entries:
            if entry.content and entry.content.strip():
                skipped.append(entry.id)
                continue

            raw_text = _parse_file_content(entry.file_url)
            if raw_text.startswith("["):
                failed.append(f"{entry.id}({raw_text})")
                continue

            try:
                summary = _summarize_with_llm(raw_text)
            except Exception as e:
                failed.append(f"{entry.id}({_public_llm_error(e)})")
                continue

            entry.content = summary[:5000]
            db.commit()
            success.append(entry.id)

        msg = f"完成: {len(success)}条 {success}；跳过(已有内容): {len(skipped)}条；失败: {len(failed)}条 {failed}"
        return R.ok(msg)


@router.get("/", response_model=R[None])
def knowledge_base_root() -> R[None]:
    return R.ok(None)
