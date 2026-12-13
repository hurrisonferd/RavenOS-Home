#!/usr/bin/env python3
"""Stage a verified owner-supplied portrait pack into the existing candidate overlay only."""
import argparse
import hashlib
import os
from pathlib import Path
from zipfile import ZipFile

OWNERS = {"KYU", "PAIMON", "LUMA", "SYLPH", "QIRA", "NYX"}
ROOT = Path(__file__).resolve().parent / "iappyx-overlay/src/launcher/app/src/main/assets/ravenos/faeryware/portraits"


def stage(pack, root=ROOT, check_only=False):
    rows = (root / "portrait-index.tsv").read_text(encoding="utf-8").splitlines()
    expected = {}
    for row in rows:
        owner, size, digest = row.split("\t")
        name = owner.lower() + ".png"
        size = int(size)
        if (owner not in OWNERS or name in expected or not 1 <= size <= 600000
                or len(digest) != 64 or any(c not in "0123456789abcdef" for c in digest)):
            raise ValueError("Invalid portrait index")
        expected[name] = (size, digest)
    if set(expected) != {owner.lower() + ".png" for owner in OWNERS}:
        raise ValueError("Incomplete portrait index")
    verified = {}
    with ZipFile(pack) as archive:
        if len(archive.infolist()) != len(expected) or set(archive.namelist()) != set(expected):
            raise ValueError("Unexpected or duplicate archive entry")
        for name, (size, digest) in expected.items():
            if archive.getinfo(name).file_size != size:
                raise ValueError("Size mismatch: " + name)
            with archive.open(name) as stream:
                data = stream.read(size + 1)
            if len(data) != size or hashlib.sha256(data).hexdigest() != digest:
                raise ValueError("Digest mismatch: " + name)
            verified[name] = data
    if check_only:
        return len(verified)
    for name, data in verified.items():
        target = root / name
        if target.is_symlink() or (target.exists() and (not target.is_file() or target.stat().st_size != len(data) or target.read_bytes() != data)):
            raise ValueError("Existing asset differs; refusing replacement: " + name)
    created = []
    try:
        for name, data in verified.items():
            target = root / name
            if target.exists():
                continue
            fd = os.open(target, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o644)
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
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    print(f"PORTRAITS {'VERIFIED' if args.check else 'STAGED'}: {stage(args.pack, check_only=args.check)}/6")
