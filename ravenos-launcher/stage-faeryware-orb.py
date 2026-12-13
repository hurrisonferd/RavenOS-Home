#!/usr/bin/env python3
"""Stage the approved private orb build input; never fetch or publish artwork."""
import argparse
import hashlib
import os
from pathlib import Path
from zipfile import ZipFile

EXPECTED = {
    "kyu-orb-hover.webp": {(307604, "6393ff3322585c91b3204cbfbc3cfe2a4b975753e00e6791a5ea1bc1c679874a")},
    "kyu-orb-expressions.png": {
        (405696, "4adbbdcf97f48db7b4ce2428c1961d482d44c68979597cc896d327d228c046cb"),
        (405206, "5e68e5b7ef209dbe8a21352794a85bd454d2c7373837e207ca0c0d0e5dff9d4b"),
    },
}

 
def verify_entry(archive, name, specs):
    size = archive.getinfo(name).file_size
    if size not in {v[0] for v in specs}:
        raise ValueError("Size mismatch: " + name)
    with archive.open(name) as stream:
        data = stream.read(size + 1)
    if (len(data), hashlib.sha256(data).hexdigest()) not in specs or len(data) != size:
        raise ValueError("Digest mismatch: " + name)
    return data


def verify_apk(apk, pack):
    with ZipFile(pack) as source, ZipFile(apk) as archive:
        for name, specs in EXPECTED.items():
            path = "assets/ravenos/faeryware/" + name
            if archive.namelist().count(path) != 1:
                raise ValueError("Missing or duplicate bundled asset: " + name)
            if verify_entry(source, name, specs) != verify_entry(archive, path, specs):
                raise ValueError("APK asset differs from staging input: " + name)
    return len(EXPECTED)


def stage(pack, root, check_only=False):
    verified = {}
    with ZipFile(pack) as archive:
        if len(archive.infolist()) != len(EXPECTED) or set(archive.namelist()) != set(EXPECTED):
            raise ValueError("Unexpected, missing or duplicate asset")
        for name, specs in EXPECTED.items():
            verified[name] = verify_entry(archive, name, specs)
    if check_only:
        return len(verified)
    root = Path(root)
    if any(p.is_symlink() for p in (root, *root.parents)):
        raise ValueError("Symlink staging path refused")
    root.mkdir(parents=True, exist_ok=True)
    for name, data in verified.items():
        target = root / name
        if target.is_symlink() or (target.exists() and (not target.is_file() or target.stat().st_size != len(data) or target.read_bytes() != data)):
            raise ValueError("Existing asset differs: " + name)
    created = []
    try:
        for name, data in verified.items():
            target = root / name
            if target.exists():
                continue
            fd = os.open(target, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
            created.append(target)
            with os.fdopen(fd, "wb") as stream:
                stream.write(data)
    except Exception:
        for target in created:
            target.unlink(missing_ok=True)
        raise
    return len(verified)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("pack", type=Path)
    parser.add_argument("--root", type=Path)
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--verify-apk", type=Path)
    args = parser.parse_args()
    if args.verify_apk:
        print(f"BUNDLED ORB ASSETS VERIFIED: {verify_apk(args.verify_apk, args.pack)}/2")
    else:
        if args.root is None:
            parser.error("--root required for staging/check")
        print(f"ORB ASSETS {'VERIFIED' if args.check else 'STAGED'}: {stage(args.pack, args.root, args.check)}/2")
