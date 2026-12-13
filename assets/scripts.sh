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
    # Never substitute a different script. Quote suggestions for safe pasting.
    local requested=${1-} candidate name match
    local -a suggestions=()
    if [[ $requested != -* && $requested != */* && ${requested,,} == *.py && ! -e $requested ]]; then
        for candidate in ./*.[pP][yY]; do
            [[ -f $candidate ]] || continue
            name=${candidate#./}
            if [[ ${name,,} == "${requested,,}" ]]; then
                suggestions+=("$name")
            fi
        done
        if (( ${#suggestions[@]} )); then
            printf 'No se encontró %q. Comprueba las mayúsculas. Opciones disponibles:\n' "$requested" >&2
            for match in "${suggestions[@]}"; do
                printf '  python %q\n' "$match" >&2
            done
            return 2
        fi
    fi
    BASH_ENV= "$PREFIX/bin/ubuntu" --python "$@"
}

python3() { python "$@"; }
Python() { python "$@"; }
Python3() { python "$@"; }
pip() { python -Im pip "$@"; }
pip3() { python -Im pip "$@"; }
Ubuntu() { ubuntu "$@"; }
