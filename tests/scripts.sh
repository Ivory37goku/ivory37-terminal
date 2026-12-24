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
for exe in pip pip3 python Python Python3; do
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
# A second interactive session cannot erase the installation and diagnostic logs.
mkdir -p "$tmp/ivory/noble/etc" "$tmp/ivory/noble/root"
touch "$tmp/ivory/noble/etc/hosts" "$tmp/ivory/resolv.conf"
for cmd in bash apt-get; do
    cp "$tmp/ivory/noble/usr/bin/pip3" "$tmp/ivory/noble/usr/bin/$cmd"
done
printf '%s\n' '#!/bin/bash' 'echo hit >> "$HOME/lookups"' > "$tmp/ivory/resolve"
chmod +x "$tmp/ivory/resolve"
echo tools-running >"$HOME/ivory-tools.log"
echo last-check >"$HOME/ivory-ubuntu.log"
"$PREFIX/bin/ubuntu" >"$tmp/session"
grep -Fx last-check "$HOME/ivory-ubuntu.log"
grep -Fx tools-running "$HOME/ivory-tools.log"
"$PREFIX/bin/ubuntu" --check >"$tmp/check"
grep -Fx tools-running "$HOME/ivory-tools.log"
grep -F 'dpkg --print-architecture' "$HOME/ivory-ubuntu.log"
export PATH="$PREFIX/bin:$PATH"
Ubuntu --check >"$tmp/upper"
ubuntu --check >"$tmp/lower"
cmp "$tmp/upper" "$tmp/lower"
Ubuntu >"$tmp/interactive"
grep -Fx -- '--login' "$tmp/interactive"
if grep -Fq "dpkg --print-architecture" "$tmp/interactive"; then exit 1; fi
[[ $(wc -l < "$HOME/lookups") == 4 ]]
touch -d '2 minutes ago' "$tmp/ivory/hosts"
Ubuntu > /dev/null
[[ $(wc -l < "$HOME/lookups") == 5 ]]
touch -d '+1 second' "$tmp/ivory/resolv.conf"
Ubuntu > /dev/null
[[ $(wc -l < "$HOME/lookups") == 6 ]]

# A persisted environment must work in the easy runner and Bash even when
# its interpreter symlink only resolves inside Ubuntu.
saved="/root/.venvs/prueba uno"
envdir="$tmp/ivory/noble$saved"
mkdir -p "$envdir/bin"
touch "$envdir/pyvenv.cfg" "$envdir/paquete"
ln -s /usr/bin/python3 "$envdir/bin/python3"
printf '%s\n' "$saved" >"$tmp/ivory/noble/root/.ivory37-venv"
python -V >"$tmp/run"
grep -Fx "VIRTUAL_ENV=$saved" "$tmp/run"
grep -Fx "$saved/bin/python3" "$tmp/run"
ubuntu >"$tmp/selected"
grep -Fx "VIRTUAL_ENV=$saved" "$tmp/selected"
printf '%s\n' '/root/../../outside' >"$tmp/ivory/noble/root/.ivory37-venv"
python -V >"$tmp/run"
grep -Fx "VIRTUAL_ENV=/opt/ivory-python" "$tmp/run"
test -f "$envdir/paquete"
