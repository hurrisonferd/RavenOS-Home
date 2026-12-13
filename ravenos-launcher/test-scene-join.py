#!/usr/bin/env python3
"""JVM execution of the exact join method and its owner-native types/map.
Does not certify Android admission, permissions, posting or physical-device UX."""
from pathlib import Path
import hashlib
import subprocess
import tempfile

root = Path(__file__).resolve().parent
source = root / "iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos/RavenMetaSceneOS.kt"
s = source.read_text(encoding="utf-8")
def extract(a, b):
    assert s.count(a) == 1 and s.count(b) == 1, (a, b)
    i, j = s.index(a), s.index(b)
    assert i < j
    return s[i:j]
types = extract("    internal enum class Kind", "    // Session-only")
labels = extract("    private val friendlyPackages", "    private fun appIntro")
join = extract("    // A projection of the already-admitted", "    internal fun namedMediaBeat")
print("Join source SHA-256:", hashlib.sha256(join.encode("utf-8")).hexdigest(), flush=True)
with tempfile.TemporaryDirectory() as d:
    p = Path(d)
    owner = p / "RavenMetaSceneOS.kt"
    owner.write_text("package com.iappyx.launcher.ravenos\nobject RavenMetaSceneOS {\n" + types + labels + join + "}\n", encoding="utf-8")
    jar = p / "test.jar"
    subprocess.run(["kotlinc", str(owner), str(root / "tests/RavenSceneJoinRegression.kt"), "-include-runtime", "-d", str(jar)], check=True)
    subprocess.run(["java", "-Dfile.encoding=UTF-8", "-jar", str(jar)], check=True)
