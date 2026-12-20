#!/usr/bin/env python3
"""Fail closed when Android JUnit XML is missing, empty, or unsuccessful."""

from pathlib import Path
import sys
import xml.etree.ElementTree as ET


def check(directory: Path) -> tuple[int, int, int, int]:
    files = sorted(directory.rglob("*.xml"))
    if not files:
        raise AssertionError(f"No JUnit XML found under {directory}")
    tests = failures = errors = skipped = 0
    for file in files:
        root = ET.parse(file).getroot()
        suites = [root] if root.tag == "testsuite" else list(root.iter("testsuite"))
        for suite in suites:
            tests += int(suite.attrib.get("tests", "0"))
            failures += int(suite.attrib.get("failures", "0"))
            errors += int(suite.attrib.get("errors", "0"))
            skipped += int(suite.attrib.get("skipped", "0"))
    executed = tests - skipped
    if tests <= 0 or executed <= 0:
        raise AssertionError(f"No executed tests under {directory}: tests={tests}, skipped={skipped}")
    if failures or errors:
        raise AssertionError(
            f"Test failures under {directory}: tests={tests}, failures={failures}, errors={errors}"
        )
    print(f"{directory}: tests={tests}, executed={executed}, failures=0, errors=0, skipped={skipped}")
    return tests, failures, errors, skipped


if __name__ == "__main__":
    if len(sys.argv) < 2:
        raise SystemExit("Usage: check_test_results.py <junit-xml-directory> [...]")
    for argument in sys.argv[1:]:
        check(Path(argument))
