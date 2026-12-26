
#!/usr/bin/env python3
from pathlib import Path
import argparse
import shutil
import sys

ACTIVITY_NAME = "com.termux.agy.AgyActivity"

ACTIVITY_BLOCK = '''
        <activity
            android:name="com.termux.agy.AgyActivity"
            android:label="Antigravity"
            android:icon="@drawable/ic_antigravity"
            android:exported="true"
            android:taskAffinity="com.termux.agy"
            android:launchMode="singleTask"
            android:theme="@android:style/Theme.DeviceDefault.NoActionBar"
            android:configChanges="orientation|screenSize|keyboardHidden|uiMode"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
'''

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", default="termux")
    args = parser.parse_args()

    root = Path(__file__).resolve().parent
    project = Path(args.source).resolve()
    main_src = project / "app/src/main"

    manifest = main_src / "AndroidManifest.xml"

    required = [
        root / "AgyActivity.java",
        root / "agy.html",
        root / "pasang-antigravity.sh",
        root / "ic_antigravity.xml",
        manifest,
    ]

    for file in required:
        if not file.is_file():
            sys.exit(f"ERROR: File tidak ditemukan: {file}")

    text = manifest.read_text(encoding="utf-8")

    if ACTIVITY_NAME not in text:
        closing = "    </application>"

        if text.count(closing) != 1:
            sys.exit("ERROR: Struktur AndroidManifest.xml tidak sesuai.")

        text = text.replace(
            closing,
            ACTIVITY_BLOCK + closing,
            1
        )

        manifest.write_text(text, encoding="utf-8")

    destinations = {
        root / "AgyActivity.java":
            main_src / "java/com/termux/agy/AgyActivity.java",

        root / "agy.html":
            main_src / "assets/agy.html",

        root / "pasang-antigravity.sh":
            main_src / "assets/pasang-antigravity.sh",

        root / "ic_antigravity.xml":
            main_src / "res/drawable/ic_antigravity.xml",
    }

    for source, destination in destinations.items():
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, destination)
        print(f"OK: {source.name} -> {destination}")

    print("Antigravity overlay berhasil diterapkan!")

if __name__ == "__main__":
    main()
