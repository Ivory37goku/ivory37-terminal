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
# app/android.json names the last signed release. The source may already be ahead.
published = metadata["release"].removeprefix("v")
if metadata["file"] != f"Termux-Ivory37-{published}.apk" or not re.fullmatch(r"[0-9]+(?:\.[0-9]+)+", published):
    raise SystemExit("Revisa la versión de Android en app/android.json")
if [int(n) for n in published.split(".")] > [int(n) for n in version.split(".")]:
    raise SystemExit("El manifiesto es anterior a la APK publicada")
print(filename, code, version)
