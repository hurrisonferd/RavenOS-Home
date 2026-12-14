"""Opt-in side-by-side local package for test hosts without the previous debug key."""
from pathlib import Path
import sys

app = Path(sys.argv[1]) / 'src/launcher/app'
main = app / 'src/main'
def patch(path, before, after):
    text = path.read_text()
    if before not in text and after in text:
        return
    if before not in text:
        raise ValueError(f"Missing variant anchor in {path}")
    path.write_text(text.replace(before, after))

patch(app/'build.gradle', 'applicationId "com.ravenos.launcher"', 'applicationId "com.ravenos.launcher.kyu"')
for path in (main/'res').glob('values*/strings.xml'):
    if 'name="app_name"' in path.read_text():
        patch(path, '>RavenOS Launcher</string>', '>RavenOS Kyu</string>')
manifest = main/'AndroidManifest.xml'
patch(manifest, 'android:scheme="com.ravenos.launcher"', 'android:scheme="com.ravenos.launcher.kyu"')
patch(manifest, 'com.ravenos.launcher.TASKER_COMMAND', 'com.ravenos.launcher.kyu.TASKER_COMMAND')
for path in (main/'java/com/iappyx/launcher/ravenos').glob('*.kt'):
    text = path.read_text()
    if 'com.ravenos.launcher' in text:
        import re
        path.write_text(re.sub(r'com\.ravenos\.launcher(?!\.kyu)', 'com.ravenos.launcher.kyu', text))
