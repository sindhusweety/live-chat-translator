"""
translator_core
================

Shared, framework-agnostic translation engine for Live Chat Translator.

This package is consumed in three different contexts:

1. Desktop app (PyQt6) -- imported directly as a normal Python package.
2. Android app -- bundled and imported via Chaquopy
   (https://chaquo.com/chaquopy/), which embeds a Python interpreter
   inside the Android app so Kotlin code can call into this engine
   without any network hop.
3. Optional standalone HTTP server (server.py) -- useful for local
   development, testing, or if a future deployment wants translation
   centralized rather than embedded on-device.

Keeping this package free of FastAPI/Android/Qt imports at the top
level is intentional: it must be importable in a bare Chaquopy
environment that does not have FastAPI installed.
"""

from translator_core.engine import (
    LanguagePair,
    TranslationError,
    TranslatorEngine,
    default_engine,
)

__all__ = [
    "LanguagePair",
    "TranslationError",
    "TranslatorEngine",
    "default_engine",
]

__version__ = "0.1.0"
