#!/usr/bin/env python3
"""CLI for batch / scripted controlled translation."""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

from app.core import load_kb, ControlledTranslator


def main() -> int:
    # Windows consoles may be cp1252; avoid UnicodeEncodeError
    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
        sys.stderr.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass
    parser = argparse.ArgumentParser(description="Nuosu controlled translator CLI")
    parser.add_argument("source", help="Source string")
    parser.add_argument("--context", "-c", default="")
    parser.add_argument("--path", "-p", default="")
    parser.add_argument("--search", "-s", action="store_true", help="Search terms instead of translate")
    parser.add_argument("--ai", action="store_true", help="Also query local Ollama if available")
    args = parser.parse_args()

    kb = load_kb(ROOT)
    if args.search:
        hits = kb.search(args.source)
        for t in hits:
            print(f"[{t.term_id}] {t.source_term} -> {t.target_term or '(empty)'} | {t.status} | {t.context}")
        return 0

    tr = ControlledTranslator(kb)
    result = tr.translate(args.source, args.context, args.path)
    if args.ai:
        from app.core.translator import attach_ai_candidate
        result = attach_ai_candidate(tr, result, args.source, args.context, use_ai=True)
    print(result.format_report())
    if result.notes:
        print("\n" + result.notes)
    return 0


if __name__ == "__main__":
    sys.exit(main())
