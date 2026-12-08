#!/usr/bin/env python3
"""Build supported stock APKs and verify the emitted popup dispatcher guard."""
import argparse
import concurrent.futures
import hashlib
import json
from pathlib import Path
import re
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[2]
p = argparse.ArgumentParser(description=__doc__)
p.add_argument('--cli', type=Path, required=True)
p.add_argument('--bundle', type=Path, required=True)
p.add_argument('--trust', required=True)
p.add_argument('--stock-dir', type=Path, required=True)
p.add_argument('--keystore', type=Path, required=True)
p.add_argument('--keystore-password', default='')
p.add_argument('--jadx-jar', type=Path, required=True)
p.add_argument('--apksigner', type=Path, required=True)
p.add_argument('--work-dir', type=Path, required=True)
p.add_argument('--jobs', type=int, default=2)
args = p.parse_args()
work = args.work_dir.resolve()
work.mkdir(parents=True, exist_ok=True)
subprocess.run(['javac', '-cp', str(args.jadx_jar), '-d', str(work),
                str(Path(__file__).with_name('Verify.java'))], check=True)
versions_source = ROOT / 'shared/common/patch/src/main/kotlin/app/morphe/patches/youtube/utils/compatibility/Constants.kt'
versions = re.findall(r'"(\d+\.\d+\.\d+)"', versions_source.read_text())

def run(version):
    stock = args.stock_dir / f'YouTube v{version}.apk'
    if not stock.exists():
        print(f'MISSING {version}', flush=True)
        return dict(version=version, status='missing')
    output = work / f'YouTube v{version}.apk'
    log_path = work / f'{version}.log'
    command = [str(args.cli), 'patch', '--bundle', str(args.bundle), '--trust', args.trust,
               '--keystore', str(args.keystore), '--keystore-password', args.keystore_password,
               '--output', str(output), str(stock)]
    print(f'BUILD {version}', flush=True)
    with log_path.open('w') as log:
        result = subprocess.run(command, stdout=log, stderr=subprocess.STDOUT)
    text = log_path.read_text()
    failures = [line for line in text.splitlines() if re.search(r'\bERROR\b|patch failed|failed patch|failed to|patch skipped', line, re.I)]
    if result.returncode or failures:
        print(f'FAIL {version}: build', flush=True)
        return dict(version=version, status='fail', exit_code=result.returncode, failures=failures, log=str(log_path))
    verification = subprocess.run(['java', '-cp', f'{work}:{args.jadx_jar}', 'Verify', str(stock), str(output)], capture_output=True, text=True)
    signatures = subprocess.run([str(args.apksigner), 'verify', str(output)], capture_output=True, text=True)
    settings_ok = False
    with zipfile.ZipFile(output) as archive:
        schema = json.loads(archive.read('assets/reseam/rvx-patches/settings.json'))
    def rows(value):
        if isinstance(value, dict):
            if value.get('key') == 'revanced_disable_auto_player_popup_panels':
                yield value
            for child in value.values():
                yield from rows(child)
        elif isinstance(value, list):
            for child in value:
                yield from rows(child)
    settings = list(rows(schema))
    settings_ok = len(settings) == 1 and settings[0]['default'] is True
    status = 'pass' if verification.returncode == signatures.returncode == 0 and settings_ok else 'fail'
    detail = verification.stdout + verification.stderr
    (work / f'{version}-verification.log').write_text(detail + signatures.stdout + signatures.stderr)
    print(f'{status.upper()} {version}: DEX guard, setting, APK signature', flush=True)
    return dict(version=version, status=status, apk=str(output), log=str(log_path),
                stock_sha256=hashlib.sha256(stock.read_bytes()).hexdigest(),
                verification=detail.strip(), signature_verified=signatures.returncode == 0,
                existing_setting_default_preserved=settings_ok)

with concurrent.futures.ThreadPoolExecutor(max_workers=args.jobs) as executor:
    results = list(executor.map(run, versions))
report = dict(bundle=str(args.bundle), bundle_sha256=hashlib.sha256(args.bundle.read_bytes()).hexdigest(),
              preset='recommended', partial_builds_allowed=False, results=results,
              limitation='Static APK/DEX verification; device playback and account-specific UI behavior not tested.')
(work / 'results.json').write_text(json.dumps(report, indent=2) + '\n')
raise SystemExit(any(r['status'] == 'fail' for r in results))
