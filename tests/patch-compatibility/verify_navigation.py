#!/usr/bin/env python3
"""Check the native navigation-list contract in JADX fallback output from an APK."""
import argparse
import json
from pathlib import Path
import re


def verify(source, native_type):
    code = source.read_text()
    first = code.index("ClassicSubscriptionsLayoutPatch.addSubscriptionsPivotBarItem(")
    second = code.index("NavigationButtonsPatch.getPivotBarRendererList(", first)
    # Inspect the actual emitted path between the two extension calls. The first
    # can return an ArrayList; it must become a native list before rejoining it.
    path = code[first:second]
    native = re.escape(native_type)
    conversion = re.search(r"\b" + native + r"\s+r\d+\s*=\s*defpackage\." + native
                           + r"\.\w+\(r\d+\)", path)
    assert conversion, "Subscriptions result reaches the native list register without conversion"
    assert not re.search(r"\(defpackage\." + native + r"\)", path[:conversion.start()]), \
        "Subscriptions result is cast before native conversion"
    return dict(status="pass", source=str(source), native_list_type=native_type)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, required=True)
    parser.add_argument("--native-list-type", default="aznl", help="21.45.90 uses aznl")
    args = parser.parse_args()
    print(json.dumps(verify(args.source, args.native_list_type), indent=2))


if __name__ == "__main__":
    main()
