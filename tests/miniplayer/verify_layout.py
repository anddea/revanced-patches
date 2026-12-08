#!/usr/bin/env python3
"""Compare stock bar XML before/after patching; only the two control tags may change."""
import argparse
from pathlib import Path
import re
import subprocess

CUSTOM = "app.morphe.extension.youtube.patches.player.LegacyMiniplayerOverlayButton"


def dump(aapt, apk):
    resources = subprocess.check_output([aapt, "dump", "resources", str(apk)], text=True)
    layout = re.search(r"layout/floaty_bar_controls\n\s+\(\) \(file\) (\S+)", resources)
    assert layout, "Missing native floaty bar controls layout"
    xml = subprocess.check_output(
        [aapt, "dump", "xmltree", str(apk), "--file", layout[1]], text=True)
    return resources, re.sub(r" \(line=\d+\)", "", xml)


def verify(aapt, original, patched):
    resources, before = dump(aapt, original)
    _, after = dump(aapt, patched)
    for name in ("floaty_close_button", "floaty_play_pause_button"):
        resource_id = re.search(r"resource (0x[0-9a-f]+) id/" + name + r"\b", resources)
        assert resource_id, f"Missing native button id/{name}"
        assert re.search(r"E: " + re.escape(CUSTOM) + r"\n\s+A: .*:id\([^)]*\)=@"
                         + resource_id[1] + r"\b", after), f"Custom control missing for {name}"
    assert after.count("E: " + CUSTOM) == 2, "Unexpected number of custom controls"
    assert before == after.replace("E: " + CUSTOM, "E: ImageView"), \
        "Stock layout attributes, children, order or other tags changed"
    print(f"PASS {original.name}: both custom controls retain the exact native XML attributes")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--aapt2", required=True)
    parser.add_argument("--original", type=Path, required=True)
    parser.add_argument("--patched", type=Path, required=True)
    args = parser.parse_args()
    verify(args.aapt2, args.original, args.patched)


if __name__ == "__main__":
    main()
