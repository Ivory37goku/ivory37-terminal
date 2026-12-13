# Loaded by the login shell and the launcher's basic console.
unset BASH_ENV
ivory_scripts=/storage/emulated/0/qpython/scripts3
if [[ -f $PREFIX/../scripts-folder ]] && IFS= read -r chosen < "$PREFIX/../scripts-folder" &&
   [[ $chosen =~ ^/storage/(emulated/0|[[:xdigit:]]{4}-[[:xdigit:]]{4})/[^:]+$ && /$chosen/ != */../* ]]; then
    ivory_scripts=$chosen
fi
unset chosen
# New settings apply only when the next session loads this profile.
export IVORY_SESSION_DIR="$ivory_scripts"
if [[ -d $ivory_scripts && -r $ivory_scripts && -x $ivory_scripts ]]; then
    cd -- "$ivory_scripts" || return
else
    printf 'Carpeta no disponible · %q. Abre Guía y carpeta en la pantalla inicial.\n' "$ivory_scripts" >&2
fi
python() {
    BASH_ENV= "$PREFIX/bin/ubuntu" --python "$@"
}

python3() { python "$@"; }
Python() { python "$@"; }
pip() { python -Im pip "$@"; }
pip3() { python -Im pip "$@"; }
Ubuntu() { ubuntu "$@"; }
