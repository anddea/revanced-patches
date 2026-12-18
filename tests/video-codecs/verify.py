#!/usr/bin/env python3
"""Verify the emitted AV1 guard receives the MIME parameter and returns false on rejection."""
import argparse
import json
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
    guards = 0
    with zipfile.ZipFile(apk) as archive:
        schema = json.loads(archive.read('assets/reseam/rvx-patches/settings.json'))
    def rows(value):
        if isinstance(value, dict):
            if value.get('key') == 'revanced_video_codec':
                yield value
            for child in value.values():
                yield from rows(child)
        elif isinstance(value, list):
            for child in value:
                yield from rows(child)
    codec_rows = list(rows(schema))
    assert len(codec_rows) == 1, f'{apk}: codec setting missing or duplicated'
    row = codec_rows[0]
    assert row['default'] == 'AUTO', f'{apk}: automatic default missing'
    assert {choice['value'] for choice in row['choices']} == {'AUTO', 'DEFAULT', 'VP9'}, apk
    with tempfile.TemporaryDirectory() as temp, zipfile.ZipFile(apk) as archive:
        for name in archive.namelist():
            if not name.endswith('.dex'):
                continue
            data = archive.read(name)
            if b'allowCodec' not in data:
                continue
            dex = Path(temp) / 'classes.dex'
            dex.write_bytes(data)
            output = subprocess.check_output([str(args.dexdump), '-d', str(dex)], text=True, errors='replace')
            for method in output.split('      name          : '):
                if 'invoke-static' not in method or 'VP9CodecPatch;.allowCodec:' not in method:
                    continue
                registers = int(re.search(r'registers\s*:\s*(\d+)', method)[1])
                inputs = int(re.search(r'ins\s*:\s*(\d+)', method)[1])
                # Non-static receiver, first String, then MIME String.
                mime = registers - inputs + 2
                assert re.search(r'invoke-static \{v' + str(mime) + r'\}, .*VP9CodecPatch;\.allowCodec:', method), apk
                assert re.search(r'type\s*:\s*\x27\(Ljava/lang/String;Ljava/lang/String;ZLjava/util/Set;Ljava/util/Set;', method), apk
                assert re.search(r'if-nez.*\n.*const/4 v\d+, #int 0.*\n.*return v\d+', method), apk
                guards += 1
    assert guards == 1, f'{apk}: expected one codec guard, found {guards}'
    print(f'PASS: {apk.name}: codec guard, MIME argument and rejection return')
