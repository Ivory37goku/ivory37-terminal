#!/bin/bash
set -eu
route=/storage/emulated/0/Download/QPython/scripts3
for f in assets/scripts.sh assets/ubuntu Launcher.java; do
    grep -F "$route" "$f" >/dev/null
    if grep -F "$route/" "$f"; then exit 1; fi
done
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export PREFIX="$tmp/usr" HOME="$tmp/home"
mkdir -p "$PREFIX/bin" "$tmp/ivory/noble/usr/bin" "$HOME"
cp assets/script-dir "$tmp/ivory/"
touch "$tmp/ivory/noble/usr/bin/python3"
chmod +x "$tmp/ivory/noble/usr/bin/python3"
sed "s|$route|$tmp/scripts3|g;1c#!/bin/bash" assets/ubuntu > "$PREFIX/bin/ubuntu"
chmod +x "$PREFIX/bin/ubuntu"
sed "s|$route|$tmp/scripts3|g" assets/scripts.sh > "$tmp/profile"
printf '%s\n' '#!/bin/bash' 'printf "%s\\n" "$@"' > "$tmp/ivory/proot"
chmod +x "$tmp/ivory/proot"
cd "$HOME"
source "$tmp/profile"
[[ $PWD == "$HOME" ]]
if python nombre.py; then exit 1; fi
mkdir "$tmp/scripts3"
source "$tmp/profile"
[[ $PWD == "$tmp/scripts3" ]]
python 'mi archivo.py' 'a b' > "$tmp/args"
grep -Fx -- "--bind=$PWD:$PWD" "$tmp/args"
grep -Fx -- "--cwd=$PWD" "$tmp/args"
[[ $(tail -3 "$tmp/args") == $'/usr/bin/python3\nmi archivo.py\na b' ]]
mkdir "$tmp/scripts3/scripts3"
touch "$tmp/scripts3/scripts3/Pipwolf.py"
source "$tmp/profile"
[[ $PWD == "$tmp/scripts3/scripts3" ]]
python3 Pipwolf.py >"$tmp/args"
grep -Fx -- "--bind=$PWD:/mnt/ivory" "$tmp/args"
mkdir "$tmp/otra ruta"
touch "$tmp/otra ruta/Pipwolf.py"
printf '%s\n' "$tmp/otra ruta/Pipwolf.py" > "$tmp/ivory/selected-script"
source "$tmp/profile"
[[ $PWD == "$tmp/otra ruta" ]]
python Pipwolf.py >"$tmp/args"
grep -Fx -- "--bind=$PWD:/mnt/ivory" "$tmp/args"
grep -Fx -- "--cwd=/mnt/ivory" "$tmp/args"
