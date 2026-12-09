"""Static regression guards. Not an Android device or network test."""
from pathlib import Path
base = Path(__file__).parent
r = base / "iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos"
service = (r / "RavenScreenWatchService.kt").read_text()
activity = (r / "RavenScreenWatchActivity.kt").read_text()
overlay = (r / "RavenGoblinVisionOverlay.kt").read_text()
ocr = (r / "RavenGoblinReadOS.kt").read_text()
patch = (base / "patch-ravenos-whole-phone.py").read_text()
assert "return START_STICKY" not in service
assert "Intent.ACTION_SCREEN_OFF" in service
assert "onCapturedContentResize" in service and "onCapturedContentVisibilityChanged" in service
assert "projection?.stop()" in service and "virtualDisplay?.release()" in service
assert "android:noHistory=\"false\"" in patch
assert "Other sharing stopped" in activity
assert "createScreenCaptureIntent()" in activity
assert "RavenGoblinReadOS.submit" not in service
assert "RavenOfficeBarService.signal" not in ocr
assert 'putString("last_text"' not in ocr and "putString(KEY_TEXT" not in ocr
assert "Mode.CHIP -> if (lastNote.isBlank() && !RavenScreenWatchService.isActive(context)) Mode.FEED else Mode.COMMENT" in overlay
assert "Mode.COMMENT -> Mode.FEED" in overlay and "Mode.FEED -> Mode.CHIP" in overlay
assert "Destination: none (provider not connected)" in overlay
assert "RavenOfficeBarService.signal" not in overlay
assert "FLAG_SECURE" in overlay and "previewBitmap?.recycle()" in overlay
print("LIVE_SCREEN_BRIDGE_STATIC_BOUNDARIES_PASS; Android compile and device behavior are separate")
assert "FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_SECURE" not in overlay
assert "setPreviewSecure(true)" in overlay and "setPreviewSecure(false)" in overlay
assert "Receiving permitted pixels" in service and "Screen changed · local pixels only" in service
assert "RavenScreenWatchService.status(context)" in overlay
assert "pendingReaction = null" in overlay
print("EYE_STATUS_AND_PREVIEW_SCOPE_STATIC_PASS")

login = (r / "RavenGridLoginActivity.kt").read_text()
assert "FLAG_SECURE" not in login and "setFlags(" not in login
assert "previewCleanupBlocked = true" in overlay and "root?.visibility = View.GONE" in overlay
assert "manager.removeViewImmediate(view)" in overlay and "private_preview_cleanup_pending" in overlay
assert "if (previewCleanupBlocked) return" in overlay
canary = (base / "device-canary.sh").read_text()
assert canary.index("certificate mismatch") < canary.index('adb install -r')
assert canary.index("INSPECT_ONLY: no installation performed") < canary.index('adb install -r')
assert canary.index("installed APK backup differs") < canary.index('adb install -r')
print("SCREENSHOT_AND_INSTALL_SAFETY_STATIC_PASS; real Galaxy screenshots and signer comparison pending")
