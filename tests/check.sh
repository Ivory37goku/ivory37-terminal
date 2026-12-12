#!/usr/bin/env bash
set -euo pipefail
python3 tests/locks.py
python3 tests/tools.py
apk=Ivory37-Solo-1.10.apk
for script in build.sh native.sh runtime/*.sh assets/ubuntu assets/dev-tools assets/reparar-ubuntu ivory-dpkg; do
    bash -n "$script"
done
"$BT/apksigner" verify "$apk"
"$BT/aapt" dump badging "$apk" >out/badging.txt
grep -F "package: name='com.ivry37' versionCode='11' versionName='1.10'" out/badging.txt
grep -F "native-code: 'arm64-v8a'" out/badging.txt
python3 - "$apk" <<'PY'
from zipfile import ZipFile
from pathlib import Path
import sys
with ZipFile(sys.argv[1]) as apk:
    assert apk.testzip() is None
    assert not any(n.endswith(('.jks','.keystore','.pem')) for n in apk.namelist())
    for name in ('ubuntu','dev-tools','ivory-proot','ivory-loader','ivory-resolve','index.html','noble.tar.xz','bootstrap.zip'):
        path = 'assets/' + name
        assert apk.read(path) == Path(path).read_bytes(), path
    assert apk.read('lib/arm64-v8a/libpty.so')[:4] == b'\x7fELF'
    assert apk.read('lib/arm64-v8a/libaptcheck.so')[:4] == b'\x7fELF'
print('APK verificada')
PY
