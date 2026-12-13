#!/bin/bash
set -euo pipefail
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
sed "s|/opt/ivory-python|$tmp/env|g;s|/usr/bin/python3|$(command -v python3)|g;s|cd /root|cd $tmp|" assets/python-env > "$tmp/setup"
bash "$tmp/setup"
test -f "$tmp/env/.ready"
"$tmp/env/bin/python" -Ic 'import sys,sysconfig; assert sys.prefix != sys.base_prefix and sysconfig.get_path("purelib").startswith(sys.prefix+"/")'
for command in pip pip3; do
    "$tmp/env/bin/$command" --version
done
# A broken pip entry point must not leave the environment marked ready.
printf '%s\n' '#!/bin/sh' 'exit 42' > "$tmp/env/bin/pip3"
if bash "$tmp/setup"; then exit 1; fi
test ! -e "$tmp/env/.ready"
mv "$tmp/env/bin/pip3" "$tmp/broken"
bash "$tmp/setup"
test -x "$tmp/env/bin/pip3"
test -f "$tmp/env/.ready"
"$tmp/env/bin/Python" -Ic 'import sys; assert sys.prefix != sys.base_prefix'
