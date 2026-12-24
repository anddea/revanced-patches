#!/usr/bin/env python3
"""Check the emitted activity hook order and native media bridge in patched APKs."""
import argparse
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--dexdump', type=Path, required=True)
parser.add_argument('apks', type=Path, nargs='+')
args = parser.parse_args()
for apk in args.apks:
    activity_hooks = 0
    enabled_bridge = False
    native_bridge = False
    media_hook = False
    with tempfile.TemporaryDirectory() as temp, zipfile.ZipFile(apk) as archive:
        for name in archive.namelist():
            if not name.endswith('.dex'):
                continue
            data = archive.read(name)
            if not any(token in data for token in (b'WebViewCheck', b'MobileWebMediaRequest', b'patch_withBodyAndHeaders', b'onMediaRequest')):
                continue
            dex = Path(temp) / 'classes.dex'
            dex.write_bytes(data)
            output = subprocess.check_output([str(args.dexdump), '-d', str(dex)], text=True, errors='replace')
            for method in output.split('      name          : '):
                if re.search(r'invoke-static(?:/range)? .*WebViewCheck;\.showDialogIfNeeded:', method):
                    select = re.search(r'invoke-static(?:/range)? .*SpoofVideoStreamsPatch;\.setClientOrderToUse:', method)
                    check = re.search(r'invoke-static(?:/range)? .*WebViewCheck;\.showDialogIfNeeded:', method)
                    assert select and select.start() < check.start(), f'{apk}: WebView check precedes client selection'
                    activity_hooks += 1
                if method.startswith("'MobileWebMediaRequest'"):
                    enabled_bridge |= bool(re.search(r'const/4 v\d+, #int 1.*\n.*return v\d+', method))
                media_hook |= bool(re.search(r'invoke-static(?:/range)? .*shared/spoof/SpoofVideoStreamsPatch;\.onMediaRequest:', method))
            for klass in output.split('Class descriptor'):
                if "'Lapp/morphe/extension/shared/patches/MediaHttpRequest;'" in klass.split('Direct methods')[0]:
                    # The host class implements the interface and has concrete injected methods.
                    native_bridge |= all(re.search(r"name\s+: '" + name + r"'.*?insns size", klass, re.S)
                                         for name in ('patch_getHeaders', 'patch_withBodyAndHeaders'))
    assert activity_hooks == 1, f'{apk}: expected one activity check, got {activity_hooks}'
    assert enabled_bridge, f'{apk}: Mobile Web media bridge status was not enabled'
    assert native_bridge, f'{apk}: missing concrete native media headers/body bridge'
    assert media_hook, f'{apk}: missing native media request hook'
    print(f'PASS: {apk.name}: activity hook order, bridge status, native headers/body bridge and media hook')
