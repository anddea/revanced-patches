#!/usr/bin/env python3
"""Verify every APK, including every component of an APK set, using apksigner."""
import argparse
import json
from pathlib import Path
import subprocess
import tempfile
import zipfile


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--app-dir", type=Path, required=True)
    parser.add_argument("--apksigner", type=Path, required=True)
    parser.add_argument("--report", type=Path, required=True)
    args = parser.parse_args()
    results = []
    for artifact in sorted(args.app_dir.iterdir()):
        if artifact.suffix not in {".apk", ".apks"}:
            continue
        with tempfile.TemporaryDirectory(dir=args.app_dir.parent) as temp:
            targets = [(artifact.name, artifact)]
            if artifact.suffix == ".apks":
                targets = []
                with zipfile.ZipFile(artifact) as archive:
                    for index, name in enumerate(n for n in archive.namelist() if n.endswith(".apk")):
                        target = Path(temp) / f"{index}.apk"
                        target.write_bytes(archive.read(name))
                        targets.append((name, target))
            checks = []
            for name, target in targets:
                run = subprocess.run([str(args.apksigner.resolve()), "verify", "--verbose", str(target)],
                                     capture_output=True, text=True)
                checks.append(dict(component=name, exit_code=run.returncode, output=run.stdout + run.stderr))
            passed = bool(checks) and all(c["exit_code"] == 0 for c in checks)
            results.append(dict(artifact=str(artifact.resolve()), verified=passed, components=checks))
            print(f"{'PASS' if passed else 'FAIL'} {artifact.name}: {len(checks)} component(s)", flush=True)
    args.report.write_text(json.dumps(results, indent=2) + "\n")
    raise SystemExit(not results or not all(r["verified"] for r in results))


if __name__ == "__main__":
    main()
