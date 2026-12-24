#!/usr/bin/env bash
set -euo pipefail
sha256sum -c out/bootstrap.sha256
rustc --test pty.rs -o out/pty-smoke
out/pty-smoke
python3 tests/releases.py
python3 tests/locks.py
python3 tests/startup.py
python3 tests/inspect_project.py
node tests/terminal.cjs
bash tests/monitor.sh
python3 tests/bootstrap.py
python3 tests/tools.py
bash tests/scripts.sh
bash tests/session-env.sh
bash tests/python-env.sh
(
    tmp=$(mktemp -d)
    trap 'rm -rf "$tmp"' EXIT
    javac -d "$tmp" ScriptFolder.java tests/FolderTest.java ProjectZip.java tests/ZipTest.java TextFile.java Versions.java tests/FilesTest.java ProjectSearch.java Revisions.java PythonChoice.java tests/ChoiceTest.java tests/SearchTest.java tests/PortableTest.java
    java -ea -cp "$tmp" com.ivry37.FolderTest "$tmp"
    java -ea -cp "$tmp" com.ivry37.ZipTest "$tmp"
    java -ea -cp "$tmp" com.ivry37.FilesTest "$tmp"
    java -ea -cp "$tmp" com.ivry37.SearchTest
    java -ea -cp "$tmp" com.ivry37.ChoiceTest
    java -ea -cp "$tmp" com.ivry37.PortableTest
)
apk_info=$(python3 tests/android-version.py)
read -r apk code version <<< "$apk_info"
for script in build.sh native.sh runtime/*.sh assets/python-env assets/scripts.sh assets/ubuntu assets/dev-tools assets/reparar-ubuntu ivory-dpkg; do
    bash -n "$script"
done
"$BT/apksigner" verify "$apk"
"$BT/aapt" dump badging "$apk" >out/badging.txt
grep -F "package: name='com.ivry37' versionCode='$code' versionName='$version'" out/badging.txt
grep -F "application-label:'Termux 工V龱尺ㄚ㇌7'" out/badging.txt
grep -F "native-code: 'arm64-v8a'" out/badging.txt
python3 - "$apk" <<'PY'
from zipfile import ZipFile
from pathlib import Path
import sys
with ZipFile(sys.argv[1]) as apk:
    assert apk.testzip() is None
    assert not any(n.endswith(('.jks','.keystore','.pem')) for n in apk.namelist())
    for name in ('ivory-sums.tsv','ubuntu','python-env','scripts.sh','dev-tools','ivory-proot','ivory-loader','ivory-resolve','index.html','easy.html','easy.js','inspect_project.py','venv-session','editor.html','editor.js','jetbrains-mono.woff2','fira-code.woff2','xterm.js','addon-fit.js','addon-search.js','noble.tar.xz','bootstrap.zip'):
        path = 'assets/' + name
        assert apk.read(path) == Path(path).read_bytes(), path
    assert apk.read('lib/arm64-v8a/libpty.so')[:4] == b'\x7fELF'
    assert apk.read('lib/arm64-v8a/libaptcheck.so')[:4] == b'\x7fELF'
print('APK verificada')
PY
