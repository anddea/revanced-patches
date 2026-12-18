#!/usr/bin/env python3
"""Verify the search hook receives a factory result in JADX fallback output."""
import argparse
from pathlib import Path
import re


def verify(code, listener_type):
    hook = re.search(r"NavigationButtonsPatch\.setSearchBarOnClickListener\(r\d+, (r\d+)\)", code)
    assert hook, "Search listener hook missing"
    # Follow the actual register moves, including invocation argument shuffles.
    # A factory receiver saved before the call must not count as its result.
    origins = {}
    for line in code[:hook.start()].splitlines():
        assignment = re.search(r"\b(r\d+) = (.+)", line)
        if not assignment:
            continue
        register, value = assignment.groups()
        if re.search(r"\b" + re.escape(listener_type) + r" " + register + r" = r\d+\.\w+\(", line):
            origins[register] = "listener"
        else:
            origins[register] = origins.get(value.strip())
    assert origins.get(hook[1]) == "listener", "Search hook receives something other than the returned listener"


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, required=True)
    parser.add_argument("--listener-type", default="pwd", help="21.45.90 uses pwd")
    args = parser.parse_args()
    verify(args.source.read_text(), args.listener_type)
    print("PASS: search hook receives the returned click listener")
