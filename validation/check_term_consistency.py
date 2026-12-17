#!/usr/bin/env python3
"""Detect conflicting approved terms and basic consistency issues."""

from __future__ import annotations

import argparse
import csv
import sys
from collections import defaultdict
from pathlib import Path


def load_terms(path: Path) -> list[dict]:
    with path.open(encoding="utf-8") as f:
        reader = csv.DictReader(f)
        return list(reader)


def check(terms: list[dict]) -> list[str]:
    errors: list[str] = []
    by_source_ctx: dict[tuple[str, str], list[dict]] = defaultdict(list)
    by_target: dict[str, list[dict]] = defaultdict(list)

    for row in terms:
        status = (row.get("status") or "").strip()
        src = (row.get("source_term") or "").strip()
        ctx = (row.get("context") or "").strip()
        tgt = (row.get("target_term") or "").strip()
        if status == "已批准":
            by_source_ctx[(src, ctx)].append(row)
            if tgt:
                by_target[tgt].append(row)

    for (src, ctx), rows in by_source_ctx.items():
        targets = {r.get("target_term") for r in rows}
        if len(targets) > 1:
            errors.append(
                f"CONFLICT: source='{src}' context='{ctx}' has multiple approved targets: {targets}"
            )

    # Same target used for clearly different sources (soft warning)
    for tgt, rows in by_target.items():
        sources = {(r.get("source_term"), r.get("context")) for r in rows}
        if len(sources) > 3:
            errors.append(
                f"WARNING: target='{tgt}' used for many sources: {list(sources)[:5]}..."
            )

    # Forbid auto-approved empty targets
    for row in terms:
        if (row.get("status") or "").strip() == "已批准" and not (row.get("target_term") or "").strip():
            errors.append(f"ERROR: term_id={row.get('term_id')} is 已批准 but target empty")

    return errors


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "csv_file",
        nargs="?",
        default="terminology/aosp_terms_seed.csv",
        help="Terminology CSV path",
    )
    args = parser.parse_args()
    path = Path(args.csv_file)
    if not path.exists():
        print(f"File not found: {path}", file=sys.stderr)
        return 1
    terms = load_terms(path)
    errs = check(terms)
    if errs:
        for e in errs:
            print(e, file=sys.stderr)
        return 1 if any(e.startswith("CONFLICT") or e.startswith("ERROR") for e in errs) else 0
    print(f"OK: {len(terms)} terms, no approved conflicts")
    return 0


if __name__ == "__main__":
    sys.exit(main())
