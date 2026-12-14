"""Opt-in side-by-side local package for test hosts without the previous debug key."""
from pathlib import Path
import sys
import os

preview = os.getenv("RAVENOS_KYU_PREVIEW") == "1"
package = "com.ravenos.launcher.kyu" + (".stage" if preview else "")
label = "Kyu Stage" if preview else "RavenOS Kyu"

app = Path(sys.argv[1]) / 'src/launcher/app'
main = app / 'src/main'
def patch(path, before, after):
    text = path.read_text()
    if before not in text and after in text:
        return
    if before not in text:
        raise ValueError(f"Missing variant anchor in {path}")
    path.write_text(text.replace(before, after))

patch(app/'build.gradle', 'applicationId "com.ravenos.launcher"', f'applicationId "{package}"')
for path in (main/'res').glob('values*/strings.xml'):
    if 'name="app_name"' in path.read_text():
        patch(path, '>RavenOS Launcher</string>', f'>{label}</string>')
manifest = main/'AndroidManifest.xml'
patch(manifest, 'android:scheme="com.ravenos.launcher"', f'android:scheme="{package}"')
patch(manifest, 'com.ravenos.launcher.TASKER_COMMAND', f'{package}.TASKER_COMMAND')
for path in (main/'java/com/iappyx/launcher/ravenos').glob('*.kt'):
    text = path.read_text()
    if 'com.ravenos.launcher' in text:
        import re
        # Keep family-wide exclusions intact when two signed variants coexist.
        path.write_text(re.sub(r'(?<!startsWith\(")com\.ravenos\.launcher(?!\.kyu)', package, text))
