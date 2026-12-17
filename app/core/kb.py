"""Offline knowledge base loader for Nuosu AOSP i18n."""

from __future__ import annotations

import csv
import re
from dataclasses import dataclass, field
from pathlib import Path
from typing import Optional

# Project root: app/core/../../
ROOT = Path(__file__).resolve().parents[2]


@dataclass
class Term:
    term_id: str
    source_lang: str
    source_term: str
    target_term: str
    romanization: str
    part_of_speech: str
    domain: str
    context: str
    definition: str
    strategy: str
    status: str
    notes: str = ""

    @property
    def is_approved(self) -> bool:
        return self.status.strip() == "已批准"


@dataclass
class KnowledgeBase:
    terms: list[Term] = field(default_factory=list)
    rules_text: str = ""
    orthography_text: str = ""
    errors: list[dict] = field(default_factory=list)

    def lookup(
        self,
        source: str,
        context: str = "",
        approved_only: bool = False,
    ) -> list[Term]:
        source = source.strip()
        hits = []
        for t in self.terms:
            if t.source_term.strip() != source:
                continue
            if approved_only and not t.is_approved:
                continue
            if context and t.context and context not in t.context and t.context not in context:
                # soft match: still include but rank lower later
                hits.append(t)
            else:
                hits.insert(0, t)
        return hits

    def search(self, query: str, limit: int = 20) -> list[Term]:
        q = query.strip().lower()
        if not q:
            return []
        scored: list[tuple[int, Term]] = []
        for t in self.terms:
            score = 0
            if q in t.source_term.lower():
                score += 10
            if q in (t.target_term or "").lower():
                score += 8
            if q in (t.context or "").lower():
                score += 5
            if q in (t.domain or "").lower():
                score += 3
            if score:
                scored.append((score, t))
        scored.sort(key=lambda x: -x[0])
        return [t for _, t in scored[:limit]]


def load_terms_csv(path: Path) -> list[Term]:
    terms: list[Term] = []
    if not path.exists():
        return terms
    with path.open(encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            terms.append(
                Term(
                    term_id=row.get("term_id", ""),
                    source_lang=row.get("source_lang", "zh"),
                    source_term=row.get("source_term", ""),
                    target_term=row.get("target_term", ""),
                    romanization=row.get("romanization", ""),
                    part_of_speech=row.get("part_of_speech", ""),
                    domain=row.get("domain", ""),
                    context=row.get("context", ""),
                    definition=row.get("definition", ""),
                    strategy=row.get("strategy", ""),
                    status=row.get("status", "候选"),
                    notes=row.get("notes", ""),
                )
            )
    return terms


def load_kb(root: Optional[Path] = None) -> KnowledgeBase:
    root = root or ROOT
    kb = KnowledgeBase()
    terms_path = root / "terminology" / "aosp_terms_seed.csv"
    kb.terms = load_terms_csv(terms_path)

    rules = root / "grammar" / "rules.yaml"
    if rules.exists():
        kb.rules_text = rules.read_text(encoding="utf-8")

    ortho = root / "grammar" / "10-orthography.md"
    if ortho.exists():
        kb.orthography_text = ortho.read_text(encoding="utf-8")

    errors_path = root / "errors.tsv"
    if errors_path.exists():
        with errors_path.open(encoding="utf-8") as f:
            reader = csv.DictReader(f, delimiter="\t")
            kb.errors = list(reader)
    return kb


# Placeholder helpers (shared with validation)
PLACEHOLDER_RE = re.compile(
    r"%(\d+\$)?[sdif]|%%|<xliff:g\b[^>]*>.*?</xliff:g>|@string/\w+"
)


def extract_placeholders(text: str) -> list[str]:
    return PLACEHOLDER_RE.findall(text) if False else PLACEHOLDER_RE.findall(text)


def placeholders_intact(source: str, target: str) -> tuple[bool, str]:
    """Simple count-based check using full match strings."""
    from collections import Counter

    def counts(s: str) -> Counter:
        c: Counter = Counter()
        for m in re.finditer(r"%\d+\$[sdif]|%[sdif]|%%", s):
            c[m.group(0)] += 1
        for m in re.finditer(r'<xliff:g\b[^>]*\bid\s*=\s*["\']([^"\']+)["\']', s):
            c[f"xliff:{m.group(1)}"] += 1
        return c

    sc, tc = counts(source), counts(target)
    if sc != tc:
        return False, f"source={dict(sc)} target={dict(tc)}"
    return True, "OK"
