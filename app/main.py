#!/usr/bin/env python3
"""Entry point for Nuosu AOSP controlled translation desktop app."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from app.ui.main_window import run


def main() -> None:
    run()


if __name__ == "__main__":
    main()
