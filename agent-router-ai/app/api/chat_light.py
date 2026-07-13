from typing import Any, Dict, Optional

from fastapi import APIRouter
from fastapi.responses import StreamingResponse

from app.ai.llm_client import current_raw_settings, public_llm_error_message, resolve_llm_config
from app.ai.smart_light_agent import stream_chat_light_agent

router = APIRouter(prefix="/api/chatLight", tags=["AI Chat"])


@router.post("/chat")
async def chat(request: Dict[str, Any]) -> StreamingResponse:
    """
    POST /api/chatLight/chat — SSE 流式返回
    """
    message: str = str(request.get("message", ""))

    knowledge_id_raw = request.get("knowledgeId")
    knowledge_id: Optional[int] = None
    if knowledge_id_raw is not None and str(knowledge_id_raw).strip():
        try:
            knowledge_id = int(float(str(knowledge_id_raw)))
        except (ValueError, TypeError):
            knowledge_id = None

    print(f"[chat] 收到请求，message={repr(message)}, knowledge_id={knowledge_id}", flush=True)

    async def safe_stream():
        try:
            async for chunk in stream_chat_light_agent(message, knowledge_id=knowledge_id):
                yield chunk
        except Exception as exc:
            try:
                config = resolve_llm_config(current_raw_settings())
            except Exception:
                config = None
            safe_message = public_llm_error_message(exc, config)
            yield f"data: [ERROR] {safe_message}\n\n"
            yield "data: [DONE]\n\n"

    return StreamingResponse(safe_stream(), media_type="text/event-stream; charset=utf-8")
