"""Exact-anchor manifest wiring for the existing RavenOS launcher overlay."""
from pathlib import Path
import sys

MARKER = 'RAVENOS GRIDMCP LOGIN CANARY'
BLOCK = '''        <!-- RAVENOS GRIDMCP LOGIN CANARY: diagnostic only, no media permissions. -->
        <activity android:name=".ravenos.RavenGridLoginActivity" android:exported="false" />
        <activity android:name=".ravenos.RavenGridLoginCallbackActivity" android:exported="true" android:excludeFromRecents="true">
            <intent-filter>
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <category android:name="android.intent.category.BROWSABLE" />
                <data android:scheme="com.ravenos.launcher" android:host="oauth2redirect" android:path="/gridmcp" />
            </intent-filter>
        </activity>
'''

def patch(text: str) -> str:
    if MARKER in text:
        if text.count(BLOCK) != 1:
            raise ValueError('unexpected existing login manifest block')
        return text
    if 'RavenGridLoginActivity' in text or 'RavenGridLoginCallbackActivity' in text:
        raise ValueError('competing login activity')
    anchor = '        <!-- Push (FCM) messaging service.'
    if text.count(anchor) != 1:
        raise ValueError('upstream manifest anchor drift')
    return text.replace(anchor, BLOCK + '\n' + anchor, 1)

if __name__ == '__main__':
    path = Path(sys.argv[1]) / 'src/launcher/app/src/main/AndroidManifest.xml'
    path.write_text(patch(path.read_text(encoding='utf-8')), encoding='utf-8')
