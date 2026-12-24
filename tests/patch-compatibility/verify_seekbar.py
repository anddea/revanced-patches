#!/usr/bin/env python3
"""Check emitted gradient hooks for the 20.05.46 stale Paint receiver regression."""
import argparse
import io
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile


def dexes(blob):
    with zipfile.ZipFile(io.BytesIO(blob)) as archive:
        for name in archive.namelist():
            if name.endswith('.dex'):
                yield archive.read(name)
            elif name.endswith('.apk'):
                yield from dexes(archive.read(name))


def verify(apk, dexdump):
    hooks = 0
    with tempfile.TemporaryDirectory() as folder:
        dex = Path(folder) / 'classes.dex'
        for data in dexes(apk.read_bytes()):
            # Avoid disassembling dex files without this feature.
            if b'patch_hiddenPortraitPlayedPaint' not in data:
                continue
            dex.write_bytes(data)
            output = subprocess.run([str(dexdump), '-d', str(dex)], check=True,
                                    capture_output=True, text=True, errors='replace').stdout
            instructions = [line.split('|', 1)[1] for line in output.splitlines()
                            if re.match(r'^[0-9a-f]+:.*\|[0-9a-f]+: ', line)]
            for index, instruction in enumerate(instructions):
                if 'invoke-static' not in instruction or '.patch_hiddenPortraitPlayedPaint:' not in instruction:
                    continue
                hooks += 1
                result = re.search(r': move-result-object (v\d+)$', instructions[index + 1])
                assert result, f'{apk}: Paint result must immediately follow {instruction}'
                following = index + 2
                while re.search(r': nop', instructions[following]):
                    following += 1
                register = result[1]
                assert not re.search(
                    rf': iget-object \w+, {register}, L[^;]+;\.i:Landroid/graphics/Paint;',
                    instructions[following]), f'{apk}: stale paint field read after {instruction}'
    assert hooks, f'{apk}: no gradient hooks found'
    print(f'{apk.name}: PASS ({hooks} gradient hooks)')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--dexdump', type=Path, required=True)
    parser.add_argument('apks', type=Path, nargs='+')
    args = parser.parse_args()
    for apk in args.apks:
        verify(apk, args.dexdump)
