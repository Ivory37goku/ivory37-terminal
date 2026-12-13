#!/usr/bin/env bash
# Keep stdout compatible with "sha256sum -c". Diagnostics go to stderr.
set -euo pipefail
: "${BT:?Define BT con la carpeta de Android Build Tools}"
apk=${1:?Indica la APK de distribución}
manifest="$(dirname -- "${BASH_SOURCE[0]}")/../AndroidManifest.xml"
expected=55b9b5e71c170384cf7f70ac94f2f9688459a01a75bd56d8e57fbb552e1aa38c

signing=$("$BT/apksigner" verify --verbose --print-certs "$apk")
if ! grep -Fxq 'Number of signers: 1' <<<"$signing" ||
   ! grep -Fxq "Signer #1 certificate SHA-256 digest: $expected" <<<"$signing" ||
   ! grep -Eq '^Verified using v2 scheme .*: true$' <<<"$signing"; then
    echo 'Firma de distribución incorrecta o sin firma v2 para Android 8.' >&2
    exit 1
fi

python3 - "$manifest" "$apk" "$BT/aapt" <<'PY'
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from zipfile import ZipFile

manifest, apk, aapt = sys.argv[1:]
root = ET.parse(manifest).getroot()
android = '{http://schemas.android.com/apk/res/android}'
lines = subprocess.check_output([aapt, 'dump', 'badging', apk], encoding='utf-8').splitlines()


def field(prefix):
    values = [line[len(prefix):] for line in lines if line.startswith(prefix)]
    if len(values) != 1:
        raise SystemExit(f'Campo ausente o duplicado en APK: {prefix}')
    return values[0]


def check(label, actual, expected):
    if actual != expected:
        raise SystemExit(f'{label} incorrecto: {actual!r}, se esperaba {expected!r}')


# Validate the actual compiled identity, not the filename or CI artifact label.
package = dict(re.findall(r"(\w+)='([^']*)'", field('package: ')))
check('Identificador de distribución', root.attrib['package'], 'com.ivry37')
check('Paquete', package.get('name'), root.attrib['package'])
for attr in ('versionCode', 'versionName'):
    check(attr, package.get(attr), root.attrib[android + attr])
sdk = root.find('uses-sdk')
for attr, key in [('minSdkVersion', 'sdkVersion:'), ('targetSdkVersion', 'targetSdkVersion:')]:
    check(attr, field(key), "'" + sdk.attrib[android + attr] + "'")
check('ABI', field('native-code: '), "'arm64-v8a'")
if 'application-debuggable' in lines:
    raise SystemExit('APK de distribución marcada como depurable.')

# A directory labelled arm64-v8a alone does not establish ELF architecture.
with ZipFile(apk) as archive:
    libraries = [n for n in archive.namelist() if n.startswith('lib/') and n.endswith('.so')]
    for lib in ('libpty.so', 'libaptcheck.so'):
        check(lib, libraries.count('lib/arm64-v8a/' + lib), 1)
    for name in libraries:
        with archive.open(name) as binary:
            header = binary.read(20)
        if (not name.startswith('lib/arm64-v8a/') or header[:6] != b'\x7fELF\x02\x01'
                or header[18:20] != b'\xb7\x00'):
            raise SystemExit(f'Biblioteca incompatible con ARM64: {name}')
PY

sha256sum -- "$apk"
