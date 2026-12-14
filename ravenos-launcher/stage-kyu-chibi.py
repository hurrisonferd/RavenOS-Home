#!/usr/bin/env python3
"""Stage only the reviewed hover-pilot input; private art never enters source or public CI."""
import argparse
import hashlib
import pathlib
import zipfile

DIGESTS = {
    'kyu-chibi-6001.png': (370162, '55ce53109bab5dfaae41399259c5b1b4b9d6b58e29f77592a6f785e330cbbaad'),
    'kyu-chibi-6002.png': (444405, 'f70cf51d01066da1f067ac5117029cbae374d64de5d52d769c51502bcaa308f7'),
    'kyu-chibi-6003.png': (1214822, '2d26913e28db2dbe24ebd33331d7b78e82523c73f292606399614a383313a62c'),
    'kyu-chibi-6004.png': (1204183, 'ec4c73dd867b12578a54ee9b6465257e46523813d52dfa84eea932d28738e177'),
    'kyu-chibi-6005.png': (1402707, '3fb54354f3982b4f5f22b7039eebfcb874e5c427142bf7c6a0fc01e84befffef'),
}
PILOT = 'kyu-chibi-6001.png'
PREFIX = 'assets/ravenos/faeryware/chibi/'

def verify(data, name):
    size, digest = DIGESTS[name]
    if len(data) != size or hashlib.sha256(data).hexdigest() != digest:
        raise ValueError(f'Unapproved Chibi bytes: {name}')
    return data

def read_pack(path):
    with zipfile.ZipFile(path) as z:
        expected = set(DIGESTS) | {'manifest.json'}
        if set(z.namelist()) != expected or len(z.namelist()) != len(expected):
            raise ValueError('Unexpected Chibi pack members')
        for name, (size, _) in DIGESTS.items():
            if z.getinfo(name).file_size != size:
                raise ValueError(f'Unexpected Chibi member size: {name}')
        return {name: verify(z.read(name), name) for name in DIGESTS}

def stage(root, pack):
    payload = read_pack(pack) if pack else None
    root = pathlib.Path(root)
    if root.is_symlink():
        raise ValueError('Chibi stage root is a symlink')
    if root.exists():
        for item in root.iterdir():
            if item.name not in DIGESTS or item.is_symlink() or not item.is_file():
                raise ValueError('Unexpected Chibi staging content')
    if payload:
        root.mkdir(parents=True, exist_ok=True)
        (root / PILOT).write_bytes(payload[PILOT])
    for name in DIGESTS:
        if name != PILOT or not payload:
            (root / name).unlink(missing_ok=True)

def verify_apk(path, pack):
    payload = read_pack(pack) if pack else None
    with zipfile.ZipFile(path) as z:
        names = [name for name in z.namelist() if name.startswith(PREFIX) and not name.endswith('/')]
        if names != ([PREFIX + PILOT] if payload else []):
            raise ValueError('Unexpected packaged Chibi assets')
        if payload:
            if z.getinfo(PREFIX + PILOT).file_size != DIGESTS[PILOT][0]:
                raise ValueError('Unexpected packaged Chibi size')
            verify(z.read(PREFIX + PILOT), PILOT)

if __name__ == '__main__':
    p = argparse.ArgumentParser()
    p.add_argument('--pack')
    g = p.add_mutually_exclusive_group(required=True)
    g.add_argument('--root')
    g.add_argument('--verify-apk')
    args = p.parse_args()
    if args.root:
        stage(args.root, args.pack)
    else:
        verify_apk(args.verify_apk, args.pack)
    print('Chibi pilot artwork verified' if args.pack else 'No Chibi pilot artwork requested')
