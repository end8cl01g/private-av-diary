#!/usr/bin/env python3
"""Mechanical contract checks for the four linked project documents."""

from pathlib import Path
import re

ROOT = Path(__file__).resolve().parent.parent
CORE = ("STORYTELLING.md", "SOUL.md", "AGENTS.md", "ROADMAP.md")

texts = {}
for name in CORE:
    path = ROOT / name
    assert path.is_file(), f"Missing {name}"
    texts[name] = path.read_text(encoding="utf-8")
    assert "TBD" not in texts[name], f"Unresolved TBD in {name}"

for index, name in enumerate(CORE):
    following = CORE[index + 1 :]
    for target in following:
        assert target in texts[name], f"{name} does not carry the sequence to {target}"

for number in range(1, 8):
    story_id = f"STORY-{number:03d}"
    assert story_id in texts["STORYTELLING.md"], f"Missing definition {story_id}"
    assert story_id in texts["SOUL.md"], f"{story_id} is not constrained by SOUL"
    assert story_id in texts["ROADMAP.md"], f"{story_id} has no roadmap trace"

for number in range(1, 13):
    assert f"TASK-{number:03d}" in texts["ROADMAP.md"], f"Missing TASK-{number:03d}"

for name in ("README.md",) + CORE:
    for link in re.findall(r"\[[^]]+\]\(([^)]+)\)", (ROOT / name).read_text(encoding="utf-8")):
        if "://" in link or link.startswith("#"):
            continue
        target = link.split("#", 1)[0]
        if target:
            assert (ROOT / target).exists(), f"Broken link in {name}: {link}"

for name in ("README.md",) + CORE:
    text = (ROOT / name).read_text(encoding="utf-8")
    assert not re.search(r"https?://", text), f"URL remains in {name}"
    assert not re.search(r"\b\d{1,3}(?:\.\d{1,3}){3}\b", text), f"IPv4 remains in {name}"

print("docs_gate=PASS; core=4; requirements=7; tasks=12; links=present; urls=absent; ipv4=absent")
