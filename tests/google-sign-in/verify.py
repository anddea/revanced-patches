#!/usr/bin/env python3
"""Verify native TokenData ABI and private account components in rebuilt APKs."""
import argparse
import hashlib
import json
from pathlib import Path
import struct
import subprocess
import zipfile


def methods(data):
    def u32(offset):
        return struct.unpack_from('<I', data, offset)[0]

    def leb(offset):
        value = shift = 0
        while True:
            byte = data[offset]
            offset += 1
            value |= (byte & 127) << shift
            if byte < 128:
                return value, offset
            shift += 7

    strings = []
    for i in range(u32(56)):
        _, start = leb(u32(u32(60) + 4 * i))
        strings.append(data[start:data.index(b'\0', start)].decode('utf-8', errors='replace'))
    types = [strings[u32(u32(68) + 4 * i)] for i in range(u32(64))]
    protos = []
    for i in range(u32(72)):
        base = u32(76) + 12 * i
        params = u32(base + 8)
        args = [] if not params else [types[struct.unpack_from('<H', data, params + 4 + 2 * j)[0]] for j in range(u32(params))]
        protos.append('(' + ''.join(args) + ')' + types[u32(base + 4)])
    refs = []
    for i in range(u32(88)):
        owner, proto, name = struct.unpack_from('<HHI', data, u32(92) + 8 * i)
        refs.append((types[owner], strings[name], protos[proto]))
    for i in range(u32(96)):
        offset = u32(u32(100) + 32 * i + 24)
        if not offset:
            continue
        counts = []
        for _ in range(4):
            value, offset = leb(offset)
            counts.append(value)
        for _ in range(counts[0] + counts[1]):
            _, offset = leb(offset)
            _, offset = leb(offset)
        for count in counts[2:]:
            index = 0
            for _ in range(count):
                delta, offset = leb(offset)
                index += delta
                access, offset = leb(offset)
                code, offset = leb(offset)
                yield refs[index], access, code


def verify(apk, aapt2, keyring_enabled):
    definitions = {}
    with zipfile.ZipFile(apk) as archive:
        asset = 'assets/reseam-patches/helpers/keyring.apk'
        assert (asset in archive.namelist()) == keyring_enabled
        if keyring_enabled:
            keyring = archive.read(asset)
            assert hashlib.sha256(keyring).hexdigest() == 'c5bf480cfb0dce1405c27ed7b3c62da8be5e97b23e07131c272a1279e46b8675'
        for name in archive.namelist():
            if name.endswith('.dex'):
                definitions.update({ref: (access, code) for ref, access, code in methods(archive.read(name))})
    constructor = ('Lcom/google/android/gms/auth/TokenData;', '<init>', '(ILjava/lang/String;Ljava/lang/Long;ZZLjava/util/List;Ljava/lang/String;)V')
    assert constructor in definitions, f'{apk}: native TokenData constructor ABI mismatch'
    for owner, method in [('GoogleSignIn', 'tokenData'), ('GoogleSignIn', 'accountsAuthority')]:
        found = [(access, code) for (cls, name, _), (access, code) in definitions.items() if cls == f'Lapp/reseam/gmscore/signin/{owner};' and name == method]
        assert found and all(code and not access & 0x100 for access, code in found), f'{apk}: missing implementation of {method}'
    manifest = subprocess.check_output([str(aapt2), 'dump', 'xmltree', str(apk), '--file', 'AndroidManifest.xml'], text=True)
    packages = (['app.reseam.android.youtube', 'app.reseam.android.apps.youtube.music'] if keyring_enabled
                else ['anddea.youtube', 'anddea.youtube.music'])
    assert any(f'A: package="{package}"' in manifest for package in packages)
    if not keyring_enabled:
        for value in ['android.permission.REQUEST_INSTALL_PACKAGES', 'android.permission.UPDATE_PACKAGES_WITHOUT_USER_ACTION', 'app.reseam.keyring', '"app.reseam.manager"',
                      '.KeyringUpdateReceiver"', '.KeyringProvider"', '.SignInInstallReceiver"', '.SignInSetupActivity"', '.KeyringBlockedActivity"', '.SignInAgainActivity"']:
            assert value not in manifest, value
        return {'apk': apk.name, 'status': 'pass', 'keyring_installer': False}
    for value in ['android.permission.REQUEST_INSTALL_PACKAGES', 'android.permission.UPDATE_PACKAGES_WITHOUT_USER_ACTION', 'app.reseam.keyring', 'app.reseam.manager']:
        assert value in manifest, value
    for name in ['AccountsProvider', 'TokenService', 'AppAccountsService', 'KeyringProvider', 'KeyringUpdateReceiver', 'SignInInstallReceiver', 'KeyringBlockedActivity', 'SignInSetupActivity', 'SignInAgainActivity', 'SignInChoiceActivity']:
        pos = manifest.index(f'.{name}"')
        end = manifest.find('\n          E:', pos)
        component = manifest[pos:end if end >= 0 else None]
        if name == 'KeyringProvider':
            assert any(f'A: package="{pkg}"' in manifest and f'"{pkg}.reseam.keyring"' in component for pkg in packages)
            assert 'grantUriPermissions(0x0101001b)=true' in component
        if name == 'AppAccountsService':
            assert 'exported(0x01010010)=true' in component
            assert 'android.permission.BIND_ACCOUNT_AUTHENTICATOR' in component
        else:
            assert 'exported(0x01010010)=false' in component, f'{name} must be private'
    authenticator = subprocess.check_output([str(aapt2), 'dump', 'xmltree', str(apk), '--file', 'res/xml/reseam_google_authenticator.xml'], text=True)
    assert '.google"' in authenticator
    return {'apk': apk.name, 'status': 'pass', 'native_token_data_abi': True, 'account_components_protected': True}


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--aapt2', type=Path, required=True)
    parser.add_argument('--report', type=Path, required=True)
    parser.add_argument('apks', type=Path, nargs='+')
    parser.add_argument('--keyring', action='store_true')
    args = parser.parse_args()
    results = [verify(apk, args.aapt2, args.keyring) for apk in args.apks]
    args.report.write_text(json.dumps(results, indent=2) + '\n')
    print(json.dumps(results, indent=2))
