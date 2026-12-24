#!/usr/bin/env bash
set -eu
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export HOME=$tmp/root
mkdir -p "$HOME"
python3 -m venv --without-pip "$HOME/demo"
export IVORY_INITIAL_ENV=/opt/ivory-python
export PROMPT_COMMAND="$(sed "s@\^/(root|opt|home)@^$tmp/(root|opt|home)@" assets/venv-session)"
bash --noprofile --norc -i <<'INNER'
source "$HOME/demo/bin/activate"
python3 -c 'import sys;print(sys.prefix)'
exit
INNER
test "$(cat "$HOME/.ivory37-venv")" = "$HOME/demo"
export IVORY_INITIAL_ENV="$HOME/demo" VIRTUAL_ENV="$HOME/demo"
bash --noprofile --norc -i <<'INNER'
python3 -c 'import sys;print(sys.prefix)' > "$HOME/check"
deactivate
exit
INNER
test "$(cat "$HOME/check")" = "$HOME/demo"
test ! -e "$HOME/.ivory37-venv"
test -x "$HOME/demo/bin/python3"
echo "Sesión restaurada y deactivate verificados"
