#!/usr/bin/env python3
"""Apply RavenOS Launcher identity/runtime on top of the reviewed Faeryware HOUSE chassis.

Layering:
    pinned iappyx MIT chassis
        -> Faeryware HOUSE overlay
        -> RavenOS Launcher overlay

Fail-closed: exact upstream anchors are required; unexpected drift stops the build.
The RavenOS overlay directory is itself the reviewed addition set, so every file beneath it
is copied automatically. Donor source edits still require exact pinned anchors below.
"""
from __future__ import annotations

import re
import shutil
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RAVEN = ROOT / "ravenos-launcher"
HOUSE = ROOT / "faeryware" / "house"
UPSTREAM = HOUSE / "iappyxOS-Launcher"
OVERLAY = RAVEN / "iappyx-overlay"
EXPECTED_SHA = "3d0fb7517847283a3d1a173ac2d5bd54720a8af2"


def run(*args: str) -> str:
    return subprocess.check_output(args, text=True).strip()


def copy(rel: str) -> None:
    src = OVERLAY / rel
    dst = UPSTREAM / rel
    if not src.is_file():
        raise SystemExit(f"missing RavenOS overlay file: {src}")
    dst.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(src, dst)
    print(f"RavenOS copy: {rel}")


def patch_goblin_voice_manifest(text: str) -> str:
    """Add only explicit microphone declaration and Android speech-service visibility."""
    import xml.etree.ElementTree as ET
    name = "{http://schemas.android.com/apk/res/android}name"
    root = ET.fromstring(text)
    if root.tag != "manifest" or len(root.findall("application")) != 1:
        raise SystemExit("unexpected Goblin Voice manifest structure")
    if not any(x.get(name) == "android.permission.RECORD_AUDIO" for x in root.findall("uses-permission")):
        text, n = re.subn(r"(?m)^([ \t]*)<application\b", r'\1<uses-permission android:name="android.permission.RECORD_AUDIO" />' + "\n" + r"\1<application", text, count=1)
        if n != 1:
            raise SystemExit("missing application anchor for Goblin Voice")
    actions = ("android.speech.RecognitionService", "android.intent.action.TTS_SERVICE")
    declared = {x.get(name) for x in root.findall("queries/intent/action")}
    missing = [a for a in actions if a not in declared]
    if missing:
        entries = "".join(f'        <intent><action android:name="{a}" /></intent>\n' for a in missing)
        if root.find("queries") is not None:
            text, n = re.subn(r"<queries\s*>", lambda m: m.group(0) + "\n" + entries, text, count=1)
        else:
            text, n = re.subn(r"(?m)^([ \t]*)<application\b", lambda m: "    <queries>\n" + entries + "    </queries>\n" + m.group(0), text, count=1)
        if n != 1:
            raise SystemExit("missing queries/application anchor for Goblin Voice")
    updated = ET.fromstring(text)
    if not all(a in {x.get(name) for x in updated.findall("queries/intent/action")} for a in actions):
        raise SystemExit("Goblin Voice query validation failed")
    if not any(x.get(name) == "android.permission.RECORD_AUDIO" for x in updated.findall("uses-permission")):
        raise SystemExit("Goblin Voice permission validation failed")
    return text


def copy_reviewed_overlay_tree() -> None:
    files = sorted(path for path in OVERLAY.rglob("*") if path.is_file())
    if not files:
        raise SystemExit("RavenOS overlay is empty")
    for src in files:
        copy(str(src.relative_to(OVERLAY)))
    print(f"RavenOS overlay files copied: {len(files)}")


def patch_after(path: Path, marker: str, anchor: str, insertion: str) -> None:
    text = path.read_text(encoding="utf-8")
    if marker in text:
        print(f"RavenOS already present: {path.relative_to(UPSTREAM)}")
        return
    if anchor not in text:
        raise SystemExit(f"upstream drift: anchor missing in {path}: {anchor!r}")
    path.write_text(text.replace(anchor, anchor + insertion, 1), encoding="utf-8")
    print(f"RavenOS patch: {path.relative_to(UPSTREAM)}")


def patch_before(path: Path, marker: str, anchor: str, insertion: str) -> None:
    text = path.read_text(encoding="utf-8")
    if marker in text:
        print(f"RavenOS already present: {path.relative_to(UPSTREAM)}")
        return
    if anchor not in text:
        raise SystemExit(f"upstream drift: anchor missing in {path}: {anchor!r}")
    path.write_text(text.replace(anchor, insertion + anchor, 1), encoding="utf-8")
    print(f"RavenOS patch: {path.relative_to(UPSTREAM)}")


def replace_once(path: Path, marker: str, old: str, new: str) -> None:
    text = path.read_text(encoding="utf-8")
    if marker in text:
        print(f"RavenOS already present: {path.relative_to(UPSTREAM)}")
        return
    if old not in text:
        raise SystemExit(f"upstream drift: replacement anchor missing in {path}: {old!r}")
    path.write_text(text.replace(old, new, 1), encoding="utf-8")
    print(f"RavenOS replace: {path.relative_to(UPSTREAM)}")


def rebrand_strings() -> None:
    res = UPSTREAM / "src/launcher/app/src/main/res"
    touched = 0
    app_name_entries = 0
    for path in sorted(res.glob("values*/strings.xml")):
        text = path.read_text(encoding="utf-8")
        new, app_count = re.subn(
            r'(<string\s+name="app_name"[^>]*>).*?(</string>)',
            r'\1RavenOS Launcher\2', text, count=1, flags=re.S,
        )
        app_name_entries += app_count
        new = re.sub(
            r'(<string\s+name="wallpaper_label"[^>]*>).*?(</string>)',
            r'\1RavenOS Live\2', new, count=1, flags=re.S,
        )
        if new != text:
            path.write_text(new, encoding="utf-8")
            touched += 1
    if app_name_entries == 0:
        raise SystemExit("RavenOS rebrand failed: no app_name resource entries found")
    print(f"RavenOS rebrand: {touched} locale files changed; {app_name_entries} app_name entries validated")


def main() -> None:
    if not (UPSTREAM / "src").exists():
        raise SystemExit("pinned iappyx chassis is not initialized")
    actual = run("git", "-C", str(UPSTREAM), "rev-parse", "HEAD")
    if actual != EXPECTED_SHA:
        raise SystemExit(f"refusing unreviewed chassis: expected {EXPECTED_SHA}, found {actual}")

    subprocess.check_call(["python3", str(HOUSE / "apply-overlay.py")])
    copy_reviewed_overlay_tree()
    rebrand_strings()

    build_gradle = UPSTREAM / "src/launcher/app/build.gradle"
    replace_once(
        build_gradle,
        'applicationId "com.ravenos.launcher"',
        'applicationId "com.iappyx.launcher"',
        'applicationId "com.ravenos.launcher"',
    )

    # Keep the preserved Meta Goblin package identity while issuing a real upgrade version.
    current_gradle = build_gradle.read_text(encoding="utf-8")
    replace_once(
        build_gradle,
        'versionName "0.9.9"',
        'versionName "0.9.8"' if 'versionName "0.9.8"' in current_gradle else 'versionName "0.9.7"' if 'versionName "0.9.7"' in current_gradle else 'versionName "0.9.6"' if 'versionName "0.9.6"' in current_gradle else 'versionName "0.9.5"' if 'versionName "0.9.5"' in current_gradle else 'versionName "0.8.0"',
        'versionName "0.9.9"',
    )
    replace_once(
        build_gradle,
        'versionCode 18',
        'versionCode 17' if 'versionCode 17' in current_gradle else 'versionCode 16' if 'versionCode 16' in current_gradle else 'versionCode 15' if 'versionCode 15' in current_gradle else 'versionCode 14' if 'versionCode 14' in current_gradle else 'versionCode 8',
        'versionCode 18',
    )

    manifest = UPSTREAM / "src/launcher/app/src/main/AndroidManifest.xml"
    replace_once(
        manifest,
        'android:authorities="${applicationId}.provider"',
        'android:authorities="com.iappyx.launcher.provider"',
        'android:authorities="${applicationId}.provider"',
    )
    patch_before(
        manifest,
        "RAVENOS OFFICE BAR: persistent visible presence",
        "        <!-- Push (FCM) messaging service.",
        '''        <!-- RAVENOS OFFICE BAR: persistent visible presence; no hidden scraping. -->\n        <service\n            android:name=".ravenos.RavenOfficeBarService"\n            android:exported="false"\n            android:foregroundServiceType="specialUse">\n            <property\n                android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"\n                android:value="Persistent user-visible RavenOS office-member status and deterministic author notes" />\n        </service>\n\n        <!-- RAVENOS FOREGROUND AWARENESS: opt-in package-only Accessibility lane. -->\n        <service\n            android:name=".ravenos.RavenForegroundAwarenessService"\n            android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"\n            android:exported="true"\n            android:label="RavenOS Foreground Awareness">\n            <intent-filter>\n                <action android:name="android.accessibilityservice.AccessibilityService" />\n            </intent-filter>\n            <meta-data\n                android:name="android.accessibilityservice"\n                android:resource="@xml/ravenos_foreground_awareness" />\n        </service>\n\n        <!-- RAVENOS BOOT RESTORE: only restores a bar that Raven previously left enabled. -->\n        <receiver\n            android:name=".ravenos.RavenBootReceiver"\n            android:enabled="true"\n            android:exported="false">\n            <intent-filter>\n                <action android:name="android.intent.action.BOOT_COMPLETED" />\n                <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />\n            </intent-filter>\n        </receiver>\n\n        <!-- RAVENOS AMBIENT SIGNALS: ordinary device state, no extra dangerous permission. -->\n        <receiver\n            android:name=".ravenos.RavenAmbientReceiver"\n            android:enabled="true"\n            android:exported="false">\n            <intent-filter>\n                <action android:name="android.intent.action.ACTION_POWER_CONNECTED" />\n                <action android:name="android.intent.action.ACTION_POWER_DISCONNECTED" />\n                <action android:name="android.intent.action.BATTERY_LOW" />\n                <action android:name="android.intent.action.BATTERY_OKAY" />\n            </intent-filter>\n        </receiver>\n\n''',
    )
    text = manifest.read_text(encoding="utf-8")
    text = text.replace('android:label="iappyxOS notification badges"', 'android:label="RavenOS notification awareness"')
    manifest.write_text(patch_goblin_voice_manifest(text), encoding="utf-8")
    subprocess.check_call(["python3", str(RAVEN / "patch-raven-grid-login.py"), str(UPSTREAM)])

    share_helper = UPSTREAM / "src/launcher/app/src/main/java/com/iappyx/launcher/sharing/ShareHelper.kt"
    replace_once(
        share_helper,
        "RAVENOS DYNAMIC FILE PROVIDER",
        '    private const val FP_AUTHORITY = "com.iappyx.launcher.provider"\n',
        '    // RAVENOS DYNAMIC FILE PROVIDER: authority follows applicationId so donor and RavenOS can coexist.\n',
    )
    replace_once(
        share_helper,
        '"${context.packageName}.provider"',
        'FileProvider.getUriForFile(context, FP_AUTHORITY, file)',
        'FileProvider.getUriForFile(context, "${context.packageName}.provider", file)',
    )

    launcher = UPSTREAM / "src/launcher/app/src/main/java/com/iappyx/launcher/LauncherActivity.kt"
    patch_after(
        launcher,
        "RAVENOS OFFICE BAR: initial home signal",
        "        setContentView(R.layout.activity_launcher)\n",
        '''        // RAVENOS HOME AURA: zero-touch routed edge glow over Home.\n        com.iappyx.launcher.ravenos.RavenHomeAura.attach(this)\n        // RAVENOS HOME WHISPER: native routed resident card over the wallpaper.\n        com.iappyx.launcher.ravenos.RavenHomeWhisper.attach(this)\n        // RAVENOS OFFICE BAR: initial home signal\n        com.iappyx.launcher.ravenos.RavenOfficeBarService.signal(this, "HOME", "launcher:home")\n''',
    )
    patch_after(launcher, "RAVENOS OFFICE BAR: page context", "            override fun onPageSelected(position: Int) {\n",
                '''                // RAVENOS OFFICE BAR: page context\n                com.iappyx.launcher.ravenos.RavenOfficeBarService.signal(this@LauncherActivity, "ROOM", "page:$position")\n''')
    patch_after(launcher, "RAVENOS OFFICE BAR: app universe", "    private fun showAppDrawer() {\n",
                '''        // RAVENOS OFFICE BAR: app universe\n        com.iappyx.launcher.ravenos.RavenOfficeBarService.signal(this, "APP_UNIVERSE", "drawer")\n''')
    patch_after(launcher, "RAVENOS OFFICE BAR: search", "    private fun showSearch() {\n",
                '''        // RAVENOS OFFICE BAR: search\n        com.iappyx.launcher.ravenos.RavenOfficeBarService.signal(this, "SEARCH", "universal-search")\n''')

    app_lock = UPSTREAM / "src/launcher/app/src/main/java/com/iappyx/launcher/applock/AppLockManager.kt"
    patch_before(app_lock, "RAVENOS OFFICE BAR: app launch signal", "        if (!isLocked(activity, packageName)) {\n",
                 '''        // RAVENOS OFFICE BAR: app launch signal\n        com.iappyx.launcher.ravenos.RavenOfficeBarService.signal(activity, "APP_LAUNCH", "package:$packageName")\n''')

    notification_listener = UPSTREAM / "src/launcher/app/src/main/java/com/iappyx/launcher/notify/NotificationBadgeListener.kt"
    patch_after(notification_listener, "RAVENOS OFFICE BAR: notification-source signal",
                "    override fun onNotificationPosted(sbn: StatusBarNotification?) {\n        scheduleRecount()\n",
                '''        // RAVENOS OFFICE BAR: notification-source signal. Metadata only here; no body/text routing.\n        if (sbn != null) {\n            com.iappyx.launcher.ravenos.RavenOfficeBarService.signal(\n                this, "NOTIFICATION", "package:${sbn.packageName}",\n            )\n        }\n''')

    generated_widget = UPSTREAM / "src/launcher/app/src/main/java/com/iappyx/launcher/cells/GeneratedWidgetCell.kt"
    patch_after(
        generated_widget,
        "RAVENOS WIDGET OFFICE BRIDGE: capability-gated read-only office state",
        "        widgetHost.registerBridges()\n",
        '''        // RAVENOS WIDGET OFFICE BRIDGE: capability-gated read-only office state.\n        // Default deny: only ravenos_* / faeryware_resident / explicitly granted ids attach.\n        com.iappyx.launcher.ravenos.RavenWidgetOfficeModule.attach(activity, wv, widgetId)\n''',
    )

    search_panel = UPSTREAM / "src/launcher/app/src/main/java/com/iappyx/launcher/widget/SearchPanel.kt"
    replace_once(
        search_panel,
        "RAVENOS SEARCH: deterministic command grammar",
        '''                if (q.isNotEmpty()) {\n                    prefs.recordSearch(q)\n                    launchTopResult()\n                }''',
        '''                if (q.isNotEmpty()) {\n                    prefs.recordSearch(q)\n                    // RAVENOS SEARCH: deterministic command grammar runs before ordinary search launch.\n                    val command = com.iappyx.launcher.ravenos.RavenCommandRouter.execute(context, q)\n                    if (command.handled) {\n                        com.iappyx.launcher.ravenos.RavenOfficeBarService.signal(context, "SEARCH", "command:${command.message}")\n                        onRequestHide?.invoke()\n                    } else {\n                        launchTopResult()\n                    }\n                }''',
    )

    command = UPSTREAM / "src/launcher/app/src/main/java/com/iappyx/launcher/widget/CommandPanelHost.kt"
    patch_after(command, "private val systemDeckPane: com.iappyx.launcher.ravenos.RavenSystemDeckPane",
                "    private val iconsPane: ManageIconFiltersTab\n",
                "    private val systemDeckPane: com.iappyx.launcher.ravenos.RavenSystemDeckPane\n")
    patch_after(command, 'newTab().setText("SYSTEM")',
                "            addTab(newTab().setText(activity.getString(com.iappyx.launcher.R.string.tab_icons)))\n",
                '            addTab(newTab().setText("SYSTEM"))\n')
    patch_after(command, "systemDeckPane = com.iappyx.launcher.ravenos.RavenSystemDeckPane(activity)",
                "        iconsPane = ManageIconFiltersTab(activity, host = this)\n",
                "        systemDeckPane = com.iappyx.launcher.ravenos.RavenSystemDeckPane(activity)\n")
    patch_after(command, "contentFrame.addView(systemDeckPane, frameMatch())",
                "        contentFrame.addView(iconsPane, frameMatch())\n",
                "        contentFrame.addView(systemDeckPane, frameMatch())\n")
    patch_after(command, "systemDeckPane.visibility = if (index == 5)",
                "        iconsPane.visibility = if (index == 4) View.VISIBLE else View.GONE\n",
                "        systemDeckPane.visibility = if (index == 5) View.VISIBLE else View.GONE\n")
    patch_after(command, "5 -> systemDeckPane.refresh()", "            4 -> iconsPane.refresh()\n",
                "            5 -> systemDeckPane.refresh()\n")
    patch_before(command, "RAVENOS SYSTEM DECK: default command-page tab",
                 "    }\n\n    private fun frameMatch()",
                 '''        // RAVENOS SYSTEM DECK: default command-page tab\n        tabLayout.getTabAt(5)?.select()\n''')
    replace_once(
        command,
        "RAVENOS SYSTEM DECK: return default",
        '''    fun resetToAi() {\n        if (tabLayout.selectedTabPosition != 0) tabLayout.getTabAt(0)?.select()\n    }''',
        '''    fun resetToAi() {\n        // RAVENOS SYSTEM DECK: return default. Name retained for upstream API compatibility.\n        if (tabLayout.selectedTabPosition != 5) tabLayout.getTabAt(5)?.select()\n    }''',
    )

    # Keep the donor's mature :wallpaper runtime and add only the RavenOS one-way
    # Office-state channel through a separate exact-anchor patcher.
    subprocess.check_call(["python3", str(RAVEN / "patch-ravenos-wallpaper.py"), str(UPSTREAM)])
    # Navigation ergonomics are part of the canonical RavenOS build too, not CI-only magic.
    subprocess.check_call(["python3", str(RAVEN / "patch-ravenos-ergonomics.py"), str(UPSTREAM)])
    # Android HOME now lands on RavenOS-native shell; donor workspace becomes Studio.
    subprocess.check_call(["python3", str(RAVEN / "patch-ravenos-home.py"), str(UPSTREAM)])

    print(f"RavenOS Launcher overlay applied over pinned iappyx {actual} as com.ravenos.launcher")


if __name__ == "__main__":
    main()
