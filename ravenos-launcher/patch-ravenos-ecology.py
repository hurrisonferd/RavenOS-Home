#!/usr/bin/env python3
"""Wire RavenOS haunted ecology surfaces into the native Home shell."""
from __future__ import annotations

import sys
from pathlib import Path


def replace_once(path: Path, marker: str, old: str, new: str) -> None:
    text = path.read_text(encoding="utf-8")
    if marker in text:
        print(f"RavenOS ecology already present: {path}")
        return
    if old not in text:
        raise SystemExit(f"RavenOS ecology anchor missing in {path}: {old[:160]!r}")
    path.write_text(text.replace(old, new, 1), encoding="utf-8")
    print(f"RavenOS ecology patch: {path}")


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("usage: patch-ravenos-ecology.py <iappyx-root>")
    root = Path(sys.argv[1]).resolve()
    home = root / "src/launcher/app/src/main/java/com/iappyx/launcher/ravenos/RavenHomeActivity.kt"
    manifest = root / "src/launcher/app/src/main/AndroidManifest.xml"

    # Home belongs to the native overlay now. Validate its actual routes instead of
    # re-inserting the removed resident card and permanent utility controls.
    home_text = home.read_text(encoding="utf-8")
    for needle in (
        "RavenHomeAura.attach(this)", "RavenGhostHotspots.attach(this)",
        "RavenHauntRequirements.evaluateAndSignal(this)", "RavenSummoningWheel.show(this)",
        "RavenOfficeFeed.show(this)", "RavenTaskerBridge.showSetup(this)",
        "RavenCommandPalette.show(", "RavenPossessedPopup.show(",
        "RavenLocalChatDialog.choose(this)",
    ):
        if needle not in home_text:
            raise SystemExit(f"native Home ecology contract missing: {needle}")

    # Outbound automation no longer patches RavenOfficeBarService here. The canonical Goblin Vision
    # ReactionPacket mirror owns that responsibility, so every projection emits one shared event.
    # Keeping the old pre-brain OfficeBar anchor would couple this patch to a legacy trace signature.

    replace_once(
        manifest,
        "RAVENOS ECOLOGY: token-gated Tasker command receiver",
        '''    </application>''',
        '''        <!-- RAVENOS ECOLOGY: token-gated Tasker command receiver. Exported intentionally;\n             every request must carry the locally-generated RavenOS token. -->\n        <receiver\n            android:name=".ravenos.RavenTaskerReceiver"\n            android:enabled="true"\n            android:exported="true">\n            <intent-filter>\n                <action android:name="com.ravenos.launcher.TASKER_COMMAND" />\n            </intent-filter>\n        </receiver>\n\n    </application>''',
    )

    print("RAVENOS_ECOLOGY=true")


if __name__ == "__main__":
    main()
