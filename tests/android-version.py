"""Validate the APK filename and version against the Android manifest."""
import json
import re
from pathlib import Path
from xml.etree import ElementTree

manifest = ElementTree.parse("AndroidManifest.xml").getroot()
android = "{http://schemas.android.com/apk/res/android}"
version = manifest.attrib[android + "versionName"]
code = int(manifest.attrib[android + "versionCode"])
metadata = json.loads(Path("app/android.json").read_text())
if not re.fullmatch(r"[0-9]+(?:\.[0-9]+)+", version):
    raise SystemExit("Versión de Android no válida")
filename = f"Termux-Ivory37-{version}.apk"
if metadata["file"] != filename or metadata["release"] != f"v{version}":
    raise SystemExit("Revisa la versión de Android en app/android.json")
print(filename, code, version)
