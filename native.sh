set -eu
mkdir -p out/lib/arm64-v8a
LLD="$(rustc --print sysroot)/lib/rustlib/$(rustc -vV|sed -n 's/^host: //p')/bin/rust-lld"
rustc pty.rs --target aarch64-linux-android --crate-type cdylib -O -C panic=abort -C linker="$LLD" -C linker-flavor=ld.lld -C default-linker-libraries=no -L native="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/26" -l dylib=c -C link-arg=--no-undefined -C link-arg=-soname -C link-arg=libpty.so -C link-arg=-z -C link-arg=max-page-size=16384 -o out/lib/arm64-v8a/libpty.so
