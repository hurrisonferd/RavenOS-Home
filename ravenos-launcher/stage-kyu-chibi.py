#!/usr/bin/env python3
"""Stage only the digest-pinned Chibi pilot atlas from an owner-local pack."""
import argparse
import hashlib
import os
from pathlib import Path
from zipfile import ZipFile

EXPECTED = {
    'kyu-chibi-6001.png': (370162, '55ce53109bab5dfaae41399259c5b1b4b9d6b58e29f77592a6f785e330cbbaad'),
    'kyu-chibi-6002.png': (444405, 'f70cf51d01066da1f067ac5117029cbae374d64de5d52d769c51502bcaa308f7'),
    'kyu-chibi-6003.png': (1214822, '2d26913e28db2dbe24ebd33331d7b78e82523c73f292606399614a383313a62c'),
    'kyu-chibi-6004.png': (1204183, 'ec4c73dd867b12578a54ee9b6465257e46523813d52dfa84eea932d28738e177'),
    'kyu-chibi-6005.png': (1402707, '3fb54354f3982b4f5f22b7039eebfcb874e5c427142bf7c6a0fc01e84befffef'),
    'manifest.json': (2756, '3ddefe7281674d3abb1be57348638e8b00d2554508682151f5946cb2077572e0'),
}
PILOT = 'kyu-chibi-6001.png'
PREFIX = 'assets/ravenos/faeryware/chibi/'


def read_checked(archive, path, spec):
    size, digest = spec
    info = archive.getinfo(path)
    if info.is_dir() or info.file_size != size:
        raise ValueError('Unexpected size: ' + path)
    with archive.open(info) as stream:
        data = stream.read(size + 1)
    if len(data) != size or hashlib.sha256(data).hexdigest() != digest:
        raise ValueError('Digest mismatch: ' + path)
    return data


def verify_pack(pack):
    if Path(pack).stat().st_size > 6_000_000:
        raise ValueError('Pack exceeds bound')
    with ZipFile(pack) as z:
        names = z.namelist()
        if len(names) != len(EXPECTED) or set(names) != set(EXPECTED):
            raise ValueError('Missing, duplicate or unexpected pack entry')
        assets = {name: read_checked(z, name, spec) for name, spec in EXPECTED.items()}
    return assets[PILOT]


def stage(pack, root):
    root = Path(root)
    if pack is None:
        if root.is_symlink() or (root.exists() and (not root.is_dir() or any(root.iterdir()))):
            raise ValueError('Refusing stale Chibi assets; use a clean staging directory')
        return
    data = verify_pack(pack)
    if any(p.is_symlink() for p in (root, *root.parents)):
        raise ValueError('Symlink path refused')
    root.mkdir(parents=True, exist_ok=True)
    target = root / PILOT
    if set(p.name for p in root.iterdir()) - {PILOT}:
        raise ValueError('Unexpected existing Chibi asset')
    if target.is_symlink() or (target.exists() and (not target.is_file() or target.read_bytes() != data)):
        raise ValueError('Existing Chibi asset differs')
    if not target.exists():
        fd = os.open(target, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
        try:
            with os.fdopen(fd, 'wb') as stream:
                stream.write(data)
        except Exception:
            target.unlink(missing_ok=True)
            raise


def verify_apk(pack, apk):
    data = verify_pack(pack) if pack else None
    with ZipFile(apk) as z:
        if [p for p in z.namelist() if p.startswith(PREFIX) and not p.endswith('/')] != ([PREFIX + PILOT] if data is not None else []):
            raise ValueError('Unexpected APK Chibi contents')
        if data is not None and read_checked(z, PREFIX + PILOT, EXPECTED[PILOT]) != data:
            raise ValueError('APK Chibi differs')


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--pack', type=Path)
    group = p.add_mutually_exclusive_group(required=True)
    group.add_argument('--check', action='store_true')
    group.add_argument('--root', type=Path)
    group.add_argument('--verify-apk', type=Path)
    args = p.parse_args()
    if args.check:
        if args.pack is None:
            p.error('--check requires --pack')
        verify_pack(args.pack)
    elif args.root:
        stage(args.pack, args.root)
    else:
        verify_apk(args.pack, args.verify_apk)
    print('CHIBI PILOT VERIFIED: one runtime atlas; four other clips research-only' if args.pack else 'No Chibi artwork requested')
