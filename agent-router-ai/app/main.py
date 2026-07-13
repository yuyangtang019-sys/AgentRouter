from fastapi import FastAPI
from app.api.chat_light import router as chat_light_router
from app.api.knowledge_base import router as knowledge_base_router

app = FastAPI(
    title="AgentRouter AI",
    description="Python AI sidecar service — exposes the same API surface as the Java ChatLightController.",
    version="0.1.0",
)

app.include_router(chat_light_router)
app.include_router(knowledge_base_router)


@app.get("/health")
def health():
    return {"status": "ok"}
