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

 
# The historical two-asset pack remains usable for old builds.
CLIPS = {
    "kyu-4883.png": {(575108, '147fa55337b389a9f437c5c24544d6ec68ad307daab48c44641e90c2ba607b90')},
    "kyu-5494.png": {(625434, 'f0589fec928ffc9247d94fe5ce903f781d9ab5944f68acb1dc2150591f98b180')},
    "kyu-5495.png": {(623753, '12d4d9539af290120280eda93c7a0b0f4547ba72934c8616f92e906f5135116b')},
    "kyu-5496.png": {(588765, '5355ebf5eedd5dd2be9367ebab2fd5bd425d3ab3f8ea239e00dac8ae565fecd2')},
    "kyu-5498.png": {(613290, '17f6938c86059868c6fb5415c53f4a726c0d7372398bed2b5f75c3ba5e2093a0')},
    "kyu-5499.png": {(620306, '4735b95801e1eaa0882e715e2d82db2c8ea92e92f620bca8bff7d374aea991c9')},
    "kyu-5500.png": {(638372, '6ddfce99c4190d8b79ef3d011e3c0f9c48f9830cef06c4fbde84b3eb1ee74e47')},
    "kyu-5501.png": {(619610, '51126b5b2b54a726e26bf136e1abe20853496fa43fb908ad02b07d4b6c586906')},
    "kyu-5502.png": {(623245, '74e17ed20f9436d0738af7a42b3eef17f7fb9559b1821167eabc0397648c377c')},
    "kyu-5503.png": {(632471, 'eab8764f1394c7f8802e5caa32df9c2715122336ae0e7b17b635e79dee2ef242')},
    "kyu-5504.png": {(625562, '97f2d9b19bcb7cd766e1e5f0d8fb04384d43941fcb67a8c4f96060c19cf3aba5')},
    "kyu-5505.png": {(650514, '567061b935afab5213451d10bbb3f5ef00aa680f653c7e3057942f4be6d1973c')},
    "kyu-5506.png": {(633975, '597871ea13a029ce764964a8c3467d9ea247f423ed8a656349eccfb5bd8976fa')},
    "kyu-5507.png": {(587988, '1cc5c9a96e49152c50ce4a8c1ae8456cf0d9cec19da3bb58a6fa4a0cdf54c7dc')},
    "kyu-5508.png": {(638221, '6ab835475ae1d4b707cc5650623f45694eeee0866b6d015afaee0a9e8e19ea70')},
    "kyu-5509.png": {(646581, 'b569a114af5ffe47354fee48cb2d9b5f5fe85d8e704124ef555e3a9c646d0f77')},
    "kyu-5510.png": {(641948, 'b03a33e663de27c108d63e74548bec424f5ae84710c3b5e13f922703421a108f')},
    "kyu-5513.png": {(674409, 'ee5475ea23c6c4bd477f4cd30f658fa5c52087448b41d926f3d05915d283370a')},
    "kyu-5514.png": {(600600, '2587338034b2b0851c28de336e860b2922631029051502585e95fb985ad87c4f')},
    "kyu-5515.png": {(622066, '473635a2d552298dfad227c1b2aad94acf0d08420a7a0f6f6fdd220de54bd7f0')},
    "kyu-5516.png": {(622180, '6e07e29704d09107c9704fedc5183cec38ae420b9ede9dc98dbc8718a4bbdeeb')},
    "kyu-5517.png": {(607821, '158c02295d1eb0841636d08c06ba7b06ccb2761fcf69e18925efbf2538031365')},
    "kyu-5518.png": {(674560, '3f3fa2732186e54803de70dbfc957324088397fd86142ee064deed394e099c0e')},
    "kyu-5519.png": {(631950, '2a1249a7ed6eb609f87a4a69f15ddf4c40143fc9f07e0209c7301cd0cd3af13a')},
    "kyu-5520.png": {(646355, '25390632ce071eba17f4a6c886e8f283d5522986dfbaa3f479f4cb30e10102cd')},
    "kyu-5521.png": {(650145, 'e65394706a3c82965f50d595f6497a4ffb9bf9820fba236765046a98fd1dc273')},
    "kyu-5522.png": {(656914, 'f744755ebefec4978bc4048afad1acaa8e11555bc02b4498afd35d054926bb3f')},
    "kyu-5523.png": {(603420, '0e8efad71ba942924697f871f700430deb68068accba31d90510f4945934fdee')},
    "kyu-5524.png": {(614022, '08db5e301df8a36446bb7a5aaae40c317065c091749c8f475ef7a3d61af11201')},
    "kyu-5525.png": {(613078, '1e37846d4bda63fad9c0ce495e20740e36798a0d3fc207a610c41c71961d8869')},
}

CHIBI = {"hover.png": {(1316527, "a72c9c3e3a8a0d313bb9737780ddbd08ba3ff2843a3084a6a236172f0597c8a9")}}
CHIBI_PACK = (1316643, "1774c09dffd63ca21325cdc6c1e618d41eb9ced18857f210e1c2f6f16bc2f0ff")

def check_chibi_pack(pack):
    pack = Path(pack)
    if pack.stat().st_size != CHIBI_PACK[0] or hashlib.sha256(pack.read_bytes()).hexdigest() != CHIBI_PACK[1]:
        raise ValueError("Chibi pack size or digest mismatch")

def asset_name(name, chibi):
    return "chibi-hover.png" if chibi else name

def expected_for(archive, chibi=False):
    names = archive.namelist()
    required = CHIBI if chibi else (EXPECTED if set(names) == set(EXPECTED) else {**EXPECTED, **CLIPS})
    if len(names) != len(required) or set(names) != set(required):
        raise ValueError("Unexpected, missing or duplicate asset")
    return required

def verify_entry(archive, name, specs):
    size = archive.getinfo(name).file_size
    if size not in {v[0] for v in specs}:
        raise ValueError("Size mismatch: " + name)
    with archive.open(name) as stream:
        data = stream.read(size + 1)
    if (len(data), hashlib.sha256(data).hexdigest()) not in specs or len(data) != size:
        raise ValueError("Digest mismatch: " + name)
    return data


def verify_apk(apk, pack, chibi=False):
    if chibi:
        check_chibi_pack(pack)
    with ZipFile(pack) as source, ZipFile(apk) as archive:
        required = expected_for(source, chibi)
        prefix = "assets/ravenos/faeryware/" + ("chibi-" if chibi else "kyu-")
        if {p.split("/")[-1] for p in archive.namelist() if p.startswith(prefix) and p != prefix + "body.html"} != {asset_name(n, chibi) for n in required}:
            raise ValueError("Unexpected APK companion contents")
        for name, specs in required.items():
            path = "assets/ravenos/faeryware/" + asset_name(name, chibi)
            if archive.namelist().count(path) != 1:
                raise ValueError("Missing or duplicate bundled asset: " + name)
            if verify_entry(source, name, specs) != verify_entry(archive, path, specs):
                raise ValueError("APK asset differs from staging input: " + name)
    return len(required)


def stage(pack, root, check_only=False, chibi=False):
    if chibi:
        check_chibi_pack(pack)
    verified = {}
    with ZipFile(pack) as archive:
        required = expected_for(archive, chibi)
        for name, specs in required.items():
            verified[asset_name(name, chibi)] = verify_entry(archive, name, specs)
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
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--reactive", action="store_true", help="Require the complete 30-clip owner input")
    mode.add_argument("--chibi", action="store_true", help="Require the verified private Chibi hover pilot")
    args = parser.parse_args()
    if args.reactive:
        with ZipFile(args.pack) as source:
            if len(expected_for(source)) != len(EXPECTED) + len(CLIPS):
                parser.error("Reactive Kyu needs all 30 clips")
    if args.verify_apk:
        print(f"BUNDLED {'CHIBI' if args.chibi else 'ORB'} ASSETS VERIFIED: {verify_apk(args.verify_apk, args.pack, args.chibi)} assets")
    else:
        if args.root is None:
            parser.error("--root required for staging/check")
        print(f"{'CHIBI' if args.chibi else 'ORB'} ASSETS {'VERIFIED' if args.check else 'STAGED'}: {stage(args.pack, args.root, args.check, args.chibi)} assets")
