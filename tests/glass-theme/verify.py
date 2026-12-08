#!/usr/bin/env python3
"""Verify the actual embedded runtime palette and patched APK color references with aapt2."""
import argparse
import base64
import gzip
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / 'shared/common/src/main/java/app/morphe/extension/youtube/patches/theme/ThemePatch.java'


def resources(aapt2, apk):
    output = subprocess.check_output([str(aapt2), 'dump', 'resources', str(apk)], text=True)
    result = {}
    current = None
    for line in output.splitlines():
        match = re.match(r'    resource (0x[0-9a-f]+) color/(\w+)', line)
        if match:
            current = {'id': int(match[1], 16), 'values': {}}
            result[match[2]] = current
        elif line.startswith('    resource ') or line.startswith('  type '):
            current = None
        elif current is not None:
            match = re.match(r'      \(([^)]*)\) (.+)', line)
            if match:
                current['values'][match[1]] = match[2].strip()
    return result


def value(table, name, config=''):
    return table[name]['values'][config]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--aapt2', required=True, type=Path)
    parser.add_argument('--youtube-apk', required=True, type=Path)
    parser.add_argument('--music-apk', required=True, type=Path)
    args = parser.parse_args()
    source = JAVA.read_text()
    expression = source.split('private static final String COMPRESSED_TABLE =', 1)[1].split(';', 1)[0]
    table = gzip.decompress(base64.b64decode(''.join(re.findall(r'"([^"]+)"', expression))))
    with tempfile.TemporaryDirectory() as temporary:
        overlay = Path(temporary) / 'overlay.apk'
        with zipfile.ZipFile(args.youtube_apk) as apk, zipfile.ZipFile(overlay, 'w') as archive:
            archive.writestr('AndroidManifest.xml', apk.read('AndroidManifest.xml'))
            archive.writestr('resources.arsc', table)
        embedded = resources(args.aapt2, overlay)
    youtube = resources(args.aapt2, args.youtube_apk)
    music = resources(args.aapt2, args.music_apk)
    for index, stock in enumerate(('141416', '2d2d31', '2a2a2d')):
        grey = (5, 20, 25)[index]
        native = f'yt_ref_color_constants_colors_mainstage_grey{grey}'
        runtime = f'revanced_runtime_dark_theme_ref_color_constants_colors_mainstage_grey{grey}'
        assert embedded[runtime]['id'] == 0x7f062011 + index
        assert youtube[runtime]['id'] == embedded[runtime]['id']
        assert value(embedded, runtime, 'mcc802-mnc3') == '#ff' + stock
        assert value(embedded, runtime, 'mcc802-mnc2') == f'#ff1234{0x5f + index:02x}'
        assert value(youtube, native) == '@color/' + runtime
    for shade, grey in ((2, 99), (3, 95), (4, 90)):
        runtime = f'revanced_runtime_modern_white{shade}'
        assert embedded[runtime]['id'] == 0x7f062014 + shade - 2
        assert youtube[runtime]['id'] == embedded[runtime]['id']
        # Dark-background-only mode falls back to the app's original foreground shade.
        assert set(embedded[runtime]['values']) == {'mcc802-mnc1', 'mcc802-mnc3'}
        for config in embedded[runtime]['values']:
            assert value(embedded, runtime, config) == '@color/revanced_runtime_light_theme_color'
        assert value(youtube, runtime) == {2: '#fff9f9f9', 3: '#fff1f1f1', 4: '#ffe9e9e9'}[shade]
        assert value(youtube, f'yt_ref_color_constants_default_grey{grey}') == '@color/' + runtime
    for grey, black in ((25, 0), (20, 1), (10, 2), (5, 3), (1, 4)):
        assert value(youtube, f'yt_ref_color_constants_default_grey{grey}') == f'@color/revanced_runtime_dark_theme_black{black}'
    assert value(music, 'ytm_color_grey_11') == '@color/revanced_runtime_dark_theme_ytm_color_grey_11'
    assert len(embedded) == 23
    print('PASS: embedded palette IDs, Mainstage stock/custom variants, modern foreground isolation,')
    print('      YouTube 21.45 aliases and Music grey11 in the patched APK resources')


if __name__ == '__main__':
    main()
