"""
Core translation engine for Live Chat Translator.

Wraps Argos Translate (https://github.com/argosopentech/argos-translate),
a fully open-source, offline machine translation library built on
OpenNMT. No API keys, no network calls, no rate limits at runtime --
language packages are downloaded once and translation happens locally.

This module is intentionally framework-agnostic: it has no FastAPI or
Android-specific code so it can be:
  - imported directly inside the Android app via Chaquopy
  - served over HTTP by core/translator_core/server.py for desktop use
  - imported directly in a desktop PyQt app
"""

from __future__ import annotations

import functools
import logging
from dataclasses import dataclass

logger = logging.getLogger("translator_core.engine")

try:
    import argostranslate.package as argos_package
    import argostranslate.translate as argos_translate
except ImportError as exc:  # pragma: no cover - surfaced clearly at import time
    raise ImportError(
        "argostranslate is required. Install with: pip install argostranslate"
    ) from exc


@dataclass(frozen=True)
class LanguagePair:
    from_code: str
    to_code: str


class TranslationError(RuntimeError):
    """Raised when translation fails or a requested language pair is unavailable."""


class TranslatorEngine:
    """
    Thin, cached wrapper around Argos Translate.

    Usage:
        engine = TranslatorEngine()
        engine.ensure_language_pair("en", "es")
        result = engine.translate("Hello there", "en", "es")
    """

    def __init__(self) -> None:
        self._installed_pairs_cache: set[LanguagePair] | None = None

    def _refresh_installed_pairs(self) -> set[LanguagePair]:
        installed_languages = argos_translate.get_installed_languages()
        pairs: set[LanguagePair] = set()
        for lang in installed_languages:
            for translation in lang.translations_from:
                pairs.add(LanguagePair(lang.code, translation.to_lang.code))
        self._installed_pairs_cache = pairs
        return pairs

    def installed_pairs(self) -> set[LanguagePair]:
        if self._installed_pairs_cache is None:
            return self._refresh_installed_pairs()
        return self._installed_pairs_cache

    def is_pair_installed(self, from_code: str, to_code: str) -> bool:
        return LanguagePair(from_code, to_code) in self.installed_pairs()

    def list_available_packages(self):
        """Return remote package index (requires network, used for setup/download only)."""
        argos_package.update_package_index()
        return argos_package.get_available_packages()

    def install_language_pair(self, from_code: str, to_code: str) -> None:
        """
        Download and install a language package. This requires network
        access and is meant to be run once during setup/onboarding, not
        on every translation call.
        """
        available = self.list_available_packages()
        match = next(
            (p for p in available if p.from_code == from_code and p.to_code == to_code),
            None,
        )
        if match is None:
            raise TranslationError(
                f"No Argos Translate package found for {from_code} -> {to_code}"
            )
        download_path = match.download()
        argos_package.install_from_path(download_path)
        self._refresh_installed_pairs()
        logger.info("Installed language pair %s -> %s", from_code, to_code)

    def ensure_language_pair(self, from_code: str, to_code: str) -> None:
        """Install the pair if it isn't already installed locally."""
        if from_code == to_code:
            return
        if not self.is_pair_installed(from_code, to_code):
            self.install_language_pair(from_code, to_code)

    @functools.lru_cache(maxsize=512)
    def _translate_cached(self, text: str, from_code: str, to_code: str) -> str:
        return argos_translate.translate(text, from_code, to_code)

    def translate(self, text: str, from_code: str, to_code: str) -> str:
        """
        Translate `text` from `from_code` to `to_code`.

        Raises TranslationError if the language pair isn't installed.
        Caller is expected to call ensure_language_pair() during setup
        rather than relying on lazy install here, since installation
        requires network access and may take a few seconds.
        """
        if not text or not text.strip():
            return text

        if from_code == to_code:
            return text

        if not self.is_pair_installed(from_code, to_code):
            raise TranslationError(
                f"Language pair {from_code} -> {to_code} is not installed. "
                "Call ensure_language_pair() first."
            )

        try:
            return self._translate_cached(text, from_code, to_code)
        except Exception as exc:  # noqa: BLE001 - re-raise as our own error type
            raise TranslationError(f"Translation failed: {exc}") from exc


# Module-level singleton for convenience when imported directly
# (e.g. from Chaquopy inside the Android app, or a desktop script).
default_engine = TranslatorEngine()
