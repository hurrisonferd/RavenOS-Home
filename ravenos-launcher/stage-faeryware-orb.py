#!/usr/bin/env python3
"""Stage the approved private orb build input; never fetch or publish artwork."""
import argparse
import hashlib
import os
from pathlib import Path
from zipfile import ZipFile

EXPECTED = {
    "kyu-orb-hover.webp": (307604, "6393ff3322585c91b3204cbfbc3cfe2a4b975753e00e6791a5ea1bc1c679874a"),
    "kyu-orb-expressions.png": (405696, "4adbbdcf97f48db7b4ce2428c1961d482d44c68979597cc896d327d228c046cb"),
}


def stage(pack, root, check_only=False):
    verified = {}
    with ZipFile(pack) as archive:
        if len(archive.infolist()) != len(EXPECTED) or set(archive.namelist()) != set(EXPECTED):
            raise ValueError("Unexpected, missing or duplicate asset")
        for name, (size, digest) in EXPECTED.items():
            if archive.getinfo(name).file_size != size:
                raise ValueError("Size mismatch: " + name)
            with archive.open(name) as stream:
                data = stream.read(size + 1)
            if len(data) != size or hashlib.sha256(data).hexdigest() != digest:
                raise ValueError("Digest mismatch: " + name)
            verified[name] = data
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
    parser.add_argument("--root", type=Path, required=True)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    print(f"ORB ASSETS {'VERIFIED' if args.check else 'STAGED'}: {stage(args.pack, args.root, args.check)}/2")
