#!/bin/bash
set -euo pipefail
export PATH="$BT:$PATH"
JAR="$PLATFORM/android.jar"
test -f original.zip || curl -fLsS https://github.com/termux/termux-packages/releases/download/bootstrap-2026.02.12-r1%2Bapt.android-7/bootstrap-aarch64.zip -o original.zip
echo 'ea2aeba8819e517db711f8c32369e89e7c52cee73e07930ff91185e1ab93f4f3  original.zip' | sha256sum -c -
test -f assets/noble.tar.xz || curl -fLsS https://github.com/termux/proot-distro/releases/download/v4.18.0/ubuntu-noble-aarch64-pd-v4.18.0.tar.xz -o assets/noble.tar.xz
echo "91acaa786b8e2fbba56a9fd0f8a1188cee482b5c7baeed707b29ddaa9a294daa  assets/noble.tar.xz" | sha256sum -c -
bash runtime/build.sh
python3 prepare.py
npm ci --ignore-scripts
cp node_modules/@xterm/{xterm/lib/xterm.js,xterm/css/xterm.css,addon-fit/lib/addon-fit.js,addon-search/lib/addon-search.js} assets/
cat node_modules/@xterm/*/LICENSE > assets/LICENSES.txt
mkdir -p out/classes
bash native.sh
"$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android26-clang" -shared -fPIC -Wall -Werror -O2 -Wl,-z,max-page-size=16384 apt_lock.c -o out/lib/arm64-v8a/libaptcheck.so
"$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android26-clang" -Wall -Werror -O2 -Wl,-z,max-page-size=16384 resolver.c -o assets/ivory-resolve
aapt2 compile --dir res -o out/res.zip
aapt2 link --java out -I "$JAR" --manifest AndroidManifest.xml -A assets -0 zip -0 xz -o out/base.apk out/res.zip
rm -rf out/classes/com/ivry37
javac -encoding UTF-8 --release 8 -classpath "$JAR" -d out/classes AptMonitor.java Main.java Launcher.java ScriptFolder.java Bootstrap.java BootstrapSums.java Extras.java ProjectZip.java SessionService.java TextFile.java Ui.java Versions.java out/com/ivry37/R.java
d8 --min-api 26 --lib "$JAR" --output out out/classes/com/ivry37/*.class
(cd out && zip -q base.apk classes.dex lib/*/*.so)
zipalign -f 4 out/base.apk out/aligned.apk
if ! test -f private.jks; then
 keytool -genkeypair -keystore private.jks -storepass android -keypass android -alias ivory -keyalg RSA -keysize 3072 -validity 10000 -dname CN=Ivory37
fi
apksigner sign --ks private.jks --ks-pass pass:android --out Termux-Ivory37-1.23.apk out/aligned.apk
apksigner verify --verbose Termux-Ivory37-1.23.apk
