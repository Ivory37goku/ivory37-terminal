#!/usr/bin/env bash
set -euo pipefail
base=$(pwd)
mkdir -p out/runtime
cd out/runtime
fetch_source() {
    local project=$1 commit=$2
    if [[ ! -d "$project/.git" ]]; then
        git init -q "$project"
    fi
    if ! git -C "$project" cat-file -e "$commit^{commit}" 2>/dev/null; then
        git -C "$project" fetch --no-tags --depth=1 "https://github.com/termux/$project.git" "$commit"
    fi
    git -C "$project" checkout -q --detach "$commit"
    test "$(git -C "$project" rev-parse HEAD)" = "$commit"
}
fetch_source proot 313522956f1b189a231ae26e06b345c323eb8f44
fetch_source libandroid-shmem 7f0bd7e25dbdd146265aff7c6a890029e374622d
if ! git -C proot apply --reverse --check "$base/runtime/android.patch" 2>/dev/null; then
    git -C proot apply "$base/runtime/android.patch"
fi
test -f talloc.tar.gz || curl -fLsS --retry 3 https://deb.debian.org/debian/pool/main/t/talloc/talloc_2.4.2.orig.tar.gz -o talloc.tar.gz
echo '85ecf9e465e20f98f9950a52e9a411e14320bc555fa257d87697b7e7a9b1d8a6  talloc.tar.gz' | sha256sum -c -
cp "$base/runtime/offset.py" .
bash "$base/runtime/compile.sh"
cp proot/src/proot "$base/assets/ivory-proot"
cp proot/src/loader/loader "$base/assets/ivory-loader"
