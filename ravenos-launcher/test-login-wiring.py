import runpy
from pathlib import Path
from xml.etree import ElementTree as ET
p = runpy.run_path(str(Path(__file__).with_name('patch-raven-grid-login.py')))['patch']
ns = '{http://schemas.android.com/apk/res/android}'
base = '<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application>\n        <!-- Push (FCM) messaging service. -->\n</application></manifest>'
out = p(base)
root = ET.fromstring(out)
a, b = root.findall('./application/activity')
checks = [a.get(ns+'exported') == 'false', b.get(ns+'exported') == 'true', b.find('./intent-filter/data').get(ns+'scheme') == 'com.ravenos.launcher', b.find('./intent-filter/data').get(ns+'host') == 'oauth2redirect', b.find('./intent-filter/data').get(ns+'path') == '/gridmcp', p(out) == out]
for bad in [base.replace('Push (FCM)', 'Changed'), base.replace('</application>', '<activity android:name=".ravenos.RavenGridLoginActivity" /></application>')]:
    try: p(bad); checks.append(False)
    except ValueError: checks.append(True)
assert all(checks)
print(f'{len(checks)} manifest source checks passed')
