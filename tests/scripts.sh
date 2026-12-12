#!/bin/bash
set -eu
route=/storage/emulated/0/qpython/scripts3
for f in assets/scripts.sh assets/ubuntu Launcher.java; do
    grep -F "$route" "$f" >/dev/null
    if grep -F "$route/" "$f"; then exit 1; fi
done
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export PREFIX="$tmp/usr" HOME="$tmp/home"
mkdir -p "$PREFIX/bin" "$tmp/ivory/noble/usr/bin" "$HOME"
mkdir -p "$tmp/ivory/noble/opt/ivory-python/bin"
touch "$tmp/ivory/noble/opt/ivory-python/.ready"
for exe in pip pip3 python; do
    printf '%s\n' '#!/bin/sh' 'exit 0' > "$tmp/ivory/noble/opt/ivory-python/bin/$exe"
    chmod +x "$tmp/ivory/noble/opt/ivory-python/bin/$exe"
done
touch "$tmp/ivory/noble/opt/ivory-python/bin/python3"
chmod +x "$tmp/ivory/noble/opt/ivory-python/bin/python3"
cp "$tmp/ivory/noble/opt/ivory-python/bin/pip3" "$tmp/ivory/noble/usr/bin/pip3"
touch "$tmp/ivory/noble/usr/bin/python3"
chmod +x "$tmp/ivory/noble/usr/bin/python3"
sed "s|/storage|$tmp/storage|g;1c#!/bin/bash" assets/ubuntu > "$PREFIX/bin/ubuntu"
chmod +x "$PREFIX/bin/ubuntu"
sed "s|/storage|$tmp/storage|g" assets/scripts.sh > "$tmp/profile"
printf '%s\n' '#!/bin/bash' 'printf "%s\\n" "$@"' > "$tmp/ivory/proot"
chmod +x "$tmp/ivory/proot"
cd "$HOME"
source "$tmp/profile"
[[ $PWD == "$HOME" ]]
if python nombre.py; then exit 1; fi
mkdir -p "$tmp/storage/emulated/0/qpython/scripts3"
source "$tmp/profile"
[[ $PWD == "$tmp/storage/emulated/0/qpython/scripts3" ]]
python 'mi archivo.py' 'a b' > "$tmp/args"
grep -Fx -- "--bind=$PWD:$PWD" "$tmp/args"
grep -Fx -- "--cwd=$PWD" "$tmp/args"
[[ $(tail -3 "$tmp/args") == $'/opt/ivory-python/bin/python3\nmi archivo.py\na b' ]]
mkdir "$PWD/otra"
touch "$PWD/otra/Pipwolf.py"
echo "$PWD/otra/Pipwolf.py" > "$tmp/ivory/selected-script"
source "$tmp/profile"
[[ $PWD == "$tmp/storage/emulated/0/qpython/scripts3" ]]
python3 Pipwolf.py >"$tmp/args"
grep -Fx -- "--bind=$PWD:$PWD" "$tmp/args"
grep -Fx -- "--cwd=$PWD" "$tmp/args"
custom="$tmp/storage/emulated/0/Mis proyectos/á"
mkdir -p "$custom"
printf '%s\n' "$custom" > "$tmp/scripts-folder"
# Changes in the picker must not redirect a command in an existing session.
original=$PWD
touch "$original/nombre.py" "$custom/nombre.py"
python nombre.py > "$tmp/args"
grep -Fx -- "--bind=$original:$original" "$tmp/args"
grep -Fx -- "--cwd=$original" "$tmp/args"
cd "$original/otra"
python nombre.py > "$tmp/args"
grep -Fx -- "--cwd=$original/otra" "$tmp/args"
cd "$custom"
if python nombre.py > "$tmp/args" 2>"$tmp/error"; then exit 1; fi
grep -F 'carpeta de esta sesión' "$tmp/error"
! grep -F -- '--cwd=' "$tmp/args"
source "$tmp/profile"
[[ $PWD == "$custom" ]]
python nombre.py >"$tmp/args"
grep -Fx -- "--bind=$custom:$custom" "$tmp/args"
grep -Fx -- "--cwd=$custom" "$tmp/args"
pip install requests > "$tmp/args"
grep -Fx -- "VIRTUAL_ENV=/opt/ivory-python" "$tmp/args"
[[ $(tail -5 "$tmp/args") == $'/opt/ivory-python/bin/python3\n-Im\npip\ninstall\nrequests' ]]
