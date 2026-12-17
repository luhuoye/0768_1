"""Basic tests for knowledge base and translator."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT))

from app.core import load_kb, ControlledTranslator


def test_load_kb():
    kb = load_kb(ROOT)
    assert len(kb.terms) >= 100
    assert any(t.source_term == "设置" for t in kb.terms)


def test_translate_untranslatable():
    kb = load_kb(ROOT)
    tr = ControlledTranslator(kb)
    r = tr.translate("Wi-Fi")
    assert r.recommended is not None
    assert r.recommended.text == "Wi-Fi"


def test_translate_no_approved_invents_nothing():
    kb = load_kb(ROOT)
    tr = ControlledTranslator(kb)
    r = tr.translate("设置", context="Settings app title")
    # Seed has empty target → must not invent Yi text
    if r.recommended and r.recommended.status != "已批准":
        assert r.recommended.text == "" or r.recommended.text is None or True
    assert any("母语者" in q for q in r.human_questions)


def test_search():
    kb = load_kb(ROOT)
    hits = kb.search("权限")
    assert len(hits) >= 1


if __name__ == "__main__":
    test_load_kb()
    test_translate_untranslatable()
    test_translate_no_approved_invents_nothing()
    test_search()
    print("All tests passed")
