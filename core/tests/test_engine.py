"""
Basic tests for translator_core.engine.

Note: these tests require Argos Translate language packages to be
installed locally to fully exercise translate(). Tests that need a
real installed pair are skipped automatically if the pair isn't
available, so CI without network access can still run the rest.
"""

import pytest

from translator_core.engine import TranslationError, TranslatorEngine


@pytest.fixture()
def engine() -> TranslatorEngine:
    return TranslatorEngine()


def test_same_language_passthrough(engine: TranslatorEngine):
    text = "Hello world"
    assert engine.translate(text, "en", "en") == text


def test_empty_text_passthrough(engine: TranslatorEngine):
    assert engine.translate("", "en", "es") == ""
    assert engine.translate("   ", "en", "es") == "   "


def test_uninstalled_pair_raises(engine: TranslatorEngine):
    # Use an unlikely-to-be-installed pair to force the error path.
    if engine.is_pair_installed("en", "es"):
        pytest.skip("en->es happens to be installed locally; skipping negative test")
    with pytest.raises(TranslationError):
        engine.translate("Hello", "en", "es")


def test_installed_pairs_returns_set(engine: TranslatorEngine):
    pairs = engine.installed_pairs()
    assert isinstance(pairs, set)


@pytest.mark.skipif(
    not TranslatorEngine().is_pair_installed("en", "es"),
    reason="en->es language package not installed locally",
)
def test_real_translation_en_to_es(engine: TranslatorEngine):
    result = engine.translate("Hello", "en", "es")
    assert isinstance(result, str)
    assert len(result) > 0
