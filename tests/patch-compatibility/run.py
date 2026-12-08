#!/usr/bin/env python3
"""Exercise the user's run.sh and reject partial builds from --leave-out-failed."""
import argparse
import concurrent.futures
import json
import os
from pathlib import Path
import re
import subprocess

TARGETS = [
    ("YT Music", "6.20.51"), ("YT Music", "7.25.53"),
    ("YT Music", "8.30.54"), ("YT Music", "9.15.51"),
    ("YT Music", "9.40.51"), ("YouTube", "19.28.42"),
    ("YouTube", "20.05.46"), ("YouTube", "20.21.37"),
    ("YouTube", "21.13.164"), ("YouTube", "21.39.525"),
    ("YT Music", "9.45.51"), ("YouTube", "21.45.90"),
]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--run-script", type=Path, required=True)
    parser.add_argument("--app-dir", type=Path, required=True)
    parser.add_argument("--cli", type=Path, required=True)
    parser.add_argument("--bundle", type=Path, required=True)
    parser.add_argument("--keystore", type=Path, required=True)
    parser.add_argument("--work-dir", type=Path, required=True)
    parser.add_argument("--jobs", type=int, default=1)
    parser.add_argument("--versions", nargs="*", help="Only run these full version names")
    args = parser.parse_args()
    work = args.work_dir.resolve()
    for folder in ("src", "app", "logs"):
        (work / folder).mkdir(parents=True, exist_ok=True)
    cli_link = work / "reseam"
    if not cli_link.exists():
        cli_link.symlink_to(args.cli.resolve())
    env = dict(os.environ, RESEAM_BUNDLE=str(args.bundle.resolve()),
               RESEAM_KEYSTORE_P12=str(args.keystore.resolve()),
               RUST_LOG="reseam=info")
    script = str(args.run_script.resolve())

    def run(target):
        app, version = target
        name = f"{app} v{version}"
        candidates = [args.app_dir / f"{name}.{ext}" for ext in ("apk", "apkm", "apks")]
        candidates.append(args.app_dir / f"{name}..apk")
        source = next((p.resolve() for p in candidates if p.exists()), None)
        if source is None:
            print(f"MISSING {name}", flush=True)
            return dict(app=app, version=version, status="missing")
        log_path = work / "logs" / f"{name}.log"
        print(f"START {name}", flush=True)
        with log_path.open("w") as log:
            result = subprocess.run(["bash", script, "-b", str(source)], cwd=work,
                                    env=env, stdout=log, stderr=subprocess.STDOUT)
        content = re.sub(r"\x1b\[[0-9;]*m", "", log_path.read_text())
        failures = [line for line in content.splitlines()
                    if re.search(r"\bERROR\b|patch failed|failed patch|failed to|Error:", line, re.I)]
        skips = [line for line in content.splitlines() if "patch skipped" in line]
        # run.sh enables these Music-only extras for both apps. The CLI reports
        # their declared package exclusions on YouTube; they are not patch failures.
        music_extras = (
            "app.morphe.patches.music.layout.playeroverlay.playerOverlayFilterPatch",
            "app.morphe.patches.music.misc.album.albumMusicVideoPatch",
        )
        def expected_skip(line):
            if "expected version name" in line:
                return True
            return (app == "YouTube"
                    and 'reason="incompatible package: com.google.android.youtube"' in line
                    and any(extra in line for extra in music_extras))

        failures.extend(line for line in skips if not expected_skip(line))
        # An exit code of zero alone can mean run.sh produced an incomplete APK.
        passed = result.returncode == 0 and not failures and "Success!" in content
        status = "pass" if passed else "fail"
        print(f"{status.upper()} {name} ({len(failures)} failures, {len(skips)} skips)", flush=True)
        return dict(app=app, version=version, status=status, exit_code=result.returncode,
                    failures=failures, skips=skips, log=str(log_path))

    targets = [t for t in TARGETS if not args.versions or t[1] in args.versions]
    with concurrent.futures.ThreadPoolExecutor(max_workers=args.jobs) as executor:
        results = list(executor.map(run, targets))
    (work / "results.json").write_text(json.dumps(results, indent=2) + "\n")
    raise SystemExit(any(r["status"] != "pass" for r in results))


if __name__ == "__main__":
    main()
