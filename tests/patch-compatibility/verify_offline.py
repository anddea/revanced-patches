#!/usr/bin/env python3
"""Check offline drawables and new settings' icon spacing in a patched YouTube APK.

Build with Hook download actions and Visual preferences icons (Apply to all enabled).
"""
import argparse
import json
from pathlib import Path
import re
import subprocess
import zipfile


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--aapt2", type=Path, required=True)
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[2]
    resources = subprocess.run(
        [str(args.aapt2), "dump", "resources", str(args.apk)],
        check=True, capture_output=True, text=True,
    ).stdout
    drawables = root / "apps/youtube/patch/src/main/resources/youtube/settings/drawable"
    required = {p.stem for p in drawables.glob("revanced_offline_*.xml")}
    packaged = set(re.findall(r"\bdrawable/(revanced_offline_\w+)\b", resources))
    missing = required - packaged
    assert not missing, f"Offline screens reference missing drawables: {sorted(missing)}"

    with zipfile.ZipFile(args.apk) as archive:
        schema = json.loads(archive.read("assets/reseam/rvx-patches/settings.json"))
    rows = {row["key"]: row for section in schema["sections"] for row in section["settings"]}
    declarations = root / "apps/youtube/settings/src/main/kotlin/app/morphe/extension/youtube/settings/OfflineDownloadsSettings.kt"
    keys = set(re.findall(r'key = "([^"]+)"', declarations.read_text()))
    shown = keys & rows.keys()
    assert shown, "No new offline settings are shown in this APK"
    unaligned = sorted(key for key in shown if rows[key].get("icon", {}).get("paths") != [])
    assert not unaligned, f"New offline settings lack empty icon spacing: {unaligned}"
    print(f"PASS: {len(required)} offline drawables and {len(shown)} settings with empty icons")


if __name__ == "__main__":
    main()
