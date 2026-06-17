"""
Optional local HTTP server exposing the translation engine.

This is NOT used by the Android app (which calls translator_core
directly in-process via Chaquopy). It exists for:

  - the desktop app, which talks to this over localhost so it can be
    restarted/updated independently of the PyQt UI process
  - local development and manual testing (curl, Postman, etc.)
  - a future centralized deployment, if ever needed

Run locally with:
    uvicorn translator_core.server:app --host 127.0.0.1 --port 8765

This binds to localhost only by default -- do not expose this port
publicly without adding authentication, since it has no auth of its
own.
"""

from __future__ import annotations

import logging

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from translator_core.engine import TranslationError, default_engine

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("translator_core.server")

app = FastAPI(
    title="Live Chat Translator - Core Service",
    description="Local translation engine service (Argos Translate backend).",
    version="0.1.0",
)


class TranslateRequest(BaseModel):
    text: str = Field(..., min_length=1, max_length=5000)
    from_lang: str = Field(..., min_length=2, max_length=10)
    to_lang: str = Field(..., min_length=2, max_length=10)


class TranslateResponse(BaseModel):
    translated_text: str
    from_lang: str
    to_lang: str


class InstallPairRequest(BaseModel):
    from_lang: str
    to_lang: str


@app.get("/health")
def health() -> dict:
    return {"status": "ok"}


@app.get("/languages/installed")
def installed_languages() -> list[dict]:
    pairs = default_engine.installed_pairs()
    return [{"from": p.from_code, "to": p.to_code} for p in pairs]


@app.post("/languages/install")
def install_language_pair(req: InstallPairRequest) -> dict:
    try:
        default_engine.install_language_pair(req.from_lang, req.to_lang)
    except TranslationError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    return {"installed": True, "from": req.from_lang, "to": req.to_lang}


@app.post("/translate", response_model=TranslateResponse)
def translate(req: TranslateRequest) -> TranslateResponse:
    try:
        default_engine.ensure_language_pair(req.from_lang, req.to_lang)
        result = default_engine.translate(req.text, req.from_lang, req.to_lang)
    except TranslationError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    return TranslateResponse(
        translated_text=result, from_lang=req.from_lang, to_lang=req.to_lang
    )
