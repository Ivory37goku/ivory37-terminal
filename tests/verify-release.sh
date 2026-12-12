#!/bin/bash
set -euo pipefail
apk=${1:?Indica la APK de distribución}
expected=55b9b5e71c170384cf7f70ac94f2f9688459a01a75bd56d8e57fbb552e1aa38c
cert=$("$BT/apksigner" verify --print-certs "$apk" | awk '/certificate SHA-256 digest:/ {print $NF}')
[[ "$cert" == "$expected" ]] || { echo "Firma de distribución incorrecta"; exit 1; }
sha256sum "$apk"
