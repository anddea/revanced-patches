#!/usr/bin/env python3
"""Rebuild each available APK with GmsCore support and reject patch failures."""
import argparse
import concurrent.futures
import json
import os
from pathlib import Path
import subprocess

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--cli', type=Path, required=True)
parser.add_argument('--bundle', type=Path, required=True)
parser.add_argument('--trust', required=True)
parser.add_argument('--app-dir', type=Path, required=True)
parser.add_argument('--work-dir', type=Path, required=True)
parser.add_argument('--keyring', action='store_true', help='Use the Reseam Keyring package presets')
args = parser.parse_args()
args.work_dir.mkdir(parents=True, exist_ok=True)


def run(apk):
    out = args.work_dir / apk.name
    log = args.work_dir / (apk.stem + '.log')
    command = [str(args.cli), 'patch', '--bundle', str(args.bundle), '--trust', args.trust,
               '--preset', 'none', '--enable', 'GmsCore support', '--output', str(out), str(apk)]
    if args.keyring:
        command[2:2] = ['--option', 'GmsCore support.packageNameYouTube=app.reseam.android.youtube',
                        '--option', 'GmsCore support.packageNameYouTubeMusic=app.reseam.android.apps.youtube.music']
    with log.open('w') as stream:
        result = subprocess.run(command, stdout=stream, stderr=subprocess.STDOUT,
                                env={**os.environ, 'RUST_LOG': 'reseam=info'})
    content = log.read_text()
    passed = (result.returncode == 0 and out.exists()
              and 'Routed ' in content and 'patch applied' in content
              and not any(word in content for word in ['ERROR', 'patch failed', 'patch skipped']))
    row = dict(apk=apk.name, status='pass' if passed else 'fail', log=str(log), output=str(out))
    print(json.dumps(row), flush=True)
    return row


with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
    rows = list(pool.map(run, sorted(args.app_dir.glob('*.apk'))))
(args.work_dir / 'results.json').write_text(json.dumps(rows, indent=2) + '\n')
raise SystemExit(not rows or any(row['status'] != 'pass' for row in rows))
