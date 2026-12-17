#!/usr/bin/env python3
"""Check that strings only contain allowed Yi syllables + permitted punctuation/Latin."""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

# Yi Syllables + Radicals
YI_START = 0xA000
YI_END = 0xA4CF

# Common Chinese punctuation allowed in UI
ALLOWED_PUNCT = set("、。，！？；：…—·《》〈〉「」『』【】（）()[]{}%+-/=*_~@#&|\\'\" \t\n\r")

# Latin letters, digits, common symbols for abbreviations and placeholders
LATIN_RE = re.compile(r"[A-Za-z0-9]")

PLACEHOLDER_RE = re.compile(
    r"%(\d+\$)?[sdif]|%%|<xliff:g\b[^>]*>.*?</xliff:g>|@string/\w+"
)


def is_allowed_char(ch: str) -> bool:
    cp = ord(ch)
    if YI_START <= cp <= YI_END:
        return True
    if ch in ALLOWED_PUNCT:
        return True
    if LATIN_RE.match(ch):
        return True
    # Fullwidth digits and some CJK punctuation already covered; allow basic ASCII space etc.
    if cp < 128:
        return True
    return False


def check_text(text: str, path: str = "") -> list[str]:
    errors = []
    # Strip known placeholders for character check
    cleaned = PLACEHOLDER_RE.sub(" ", text)
    bad = []
    for i, ch in enumerate(cleaned):
        if not is_allowed_char(ch):
            bad.append(f"U+{ord(ch):04X} '{ch}' at {i}")
    if bad:
        errors.append(f"{path}: disallowed characters: {', '.join(bad[:10])}")
    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate Yi syllable range in text files")
    parser.add_argument("files", nargs="*", help="Files to check (default: sample)")
    parser.add_argument("--string", "-s", help="Check a single string")
    args = parser.parse_args()

    all_errors: list[str] = []
    if args.string is not None:
        all_errors.extend(check_text(args.string, "<string>"))
    for f in args.files:
        p = Path(f)
        if not p.exists():
            all_errors.append(f"missing file: {f}")
            continue
        text = p.read_text(encoding="utf-8")
        all_errors.extend(check_text(text, str(p)))

    if all_errors:
        for e in all_errors:
            print(e, file=sys.stderr)
        return 1
    print("OK: no disallowed characters found")
    return 0


if __name__ == "__main__":
    sys.exit(main())
