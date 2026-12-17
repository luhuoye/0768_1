#!/usr/bin/env python3
"""Ensure placeholders are preserved between source and target."""

from __future__ import annotations

import argparse
import re
import sys
from collections import Counter

PLACEHOLDER_PATTERNS = [
    re.compile(r"%\d+\$[sdif]"),  # %1$s
    re.compile(r"%[sdif]"),       # %s %d
    re.compile(r"%%"),
    re.compile(r"<xliff:g\b[^>]*\bid\s*=\s*[\"']([^\"']+)[\"'][^>]*>"),
    re.compile(r"@string/\w+"),
]


def extract_placeholders(text: str) -> Counter:
    found: Counter = Counter()
    for pat in PLACEHOLDER_PATTERNS:
        for m in pat.finditer(text):
            key = m.group(0)
            # normalize xliff by id if captured
            if m.lastindex:
                key = f"xliff:{m.group(1)}"
            found[key] += 1
    return found


def compare(source: str, target: str) -> list[str]:
    s = extract_placeholders(source)
    t = extract_placeholders(target)
    errors = []
    for k, v in s.items():
        if t[k] != v:
            errors.append(f"placeholder mismatch for {k}: source={v}, target={t[k]}")
    for k, v in t.items():
        if k not in s:
            errors.append(f"extra placeholder in target: {k} (count={v})")
    return errors


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", "-s", required=True)
    parser.add_argument("--target", "-t", required=True)
    args = parser.parse_args()
    errs = compare(args.source, args.target)
    if errs:
        for e in errs:
            print(e, file=sys.stderr)
        return 1
    print("OK: placeholders match")
    return 0


if __name__ == "__main__":
    sys.exit(main())
