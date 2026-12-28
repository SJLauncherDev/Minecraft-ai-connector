import os

from fastapi import FastAPI, HTTPException
from openai import AsyncOpenAI
from pydantic import BaseModel, Field

app = FastAPI(title="Minecraft AI Connector Backend")
MODEL = os.environ.get("OPENAI_MODEL", "gpt-6.3-astra")


class ChatRequest(BaseModel):
    message: str = Field(min_length=1, max_length=2000)


@app.get("/health")
async def health():
    return {"status": "ok", "service": "minecraft-ai-connector"}


@app.post("/chat")
async def chat(request: ChatRequest):
    api_key = os.environ.get("OPENAI_API_KEY")
    if not api_key:
        raise HTTPException(status_code=503, detail="OPENAI_API_KEY is not configured")

    try:
        client = AsyncOpenAI(api_key=api_key)
        response = await client.responses.create(
            model=MODEL,
            instructions=(
                "You are Minecraft AI Connector, a helpful Minecraft co-player. "
                "Answer clearly and briefly. Give safe, practical Minecraft gameplay advice."
            ),
            input=request.message,
        )
        return {"reply": response.output_text}
    except Exception:
        raise HTTPException(status_code=502, detail="The AI service could not complete the request")
