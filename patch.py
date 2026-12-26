#!/usr/bin/env python3
"""Apply the Antigravity launcher overlay to a checked-out Termux source tree."""
from __future__ import annotations

import argparse
import shutil
from pathlib import Path

ACTIVITY_NAME = "com.termux.agy.AgyActivity"
ACTIVITY_BLOCK = '''
        <!-- Antigravity companion launcher. The Termux launcher remains available. -->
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


def require_file(path: Path) -> None:
    if not path.is_file():
        raise SystemExit(f"File wajib tidak ditemukan: {path}")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", default="termux", help="Folder hasil clone termux-app")
    args = parser.parse_args()

    project = Path(args.source).resolve()
    manifest = project / "app/src/main/AndroidManifest.xml"
    main_src = project / "app/src/main"
    require_file(manifest)
    for item in ("AgyActivity.java", "agy.html", "pasang-antigravity.sh", "ic_antigravity.xml"):
        require_file(Path("app") / item if item != "ic_antigravity.xml" else Path("app/res/drawable") / item)

    text = manifest.read_text(encoding="utf-8")
    if ACTIVITY_NAME not in text:
        closing = "    </application>"
        if text.count(closing) != 1:
            raise SystemExit("Struktur AndroidManifest.xml tidak sesuai. Patch dihentikan.")
        text = text.replace(closing, ACTIVITY_BLOCK + closing, 1)
        manifest.write_text(text, encoding="utf-8")

    destinations = {
        Path("app/AgyActivity.java"): main_src / "java/com/termux/agy/AgyActivity.java",
        Path("app/agy.html"): main_src / "assets/agy.html",
        Path("app/pasang-antigravity.sh"): main_src / "assets/pasang-antigravity.sh",
        Path("app/res/drawable/ic_antigravity.xml"): main_src / "res/drawable/ic_antigravity.xml",
    }
    for source, destination in destinations.items():
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, destination)

    print("Overlay Antigravity berhasil diterapkan ke", project)
    print("Launcher Termux asli tetap dipertahankan.")


if __name__ == "__main__":
    main()
