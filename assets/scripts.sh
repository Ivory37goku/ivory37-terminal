# Loaded by the login shell and the launcher's basic console.
unset BASH_ENV
scripts=/storage/emulated/0/Download/QPython/scripts3
source "$PREFIX/../ivory/script-dir"
ivory_scripts=$scripts
if [[ -d $ivory_scripts && -r $ivory_scripts && -x $ivory_scripts ]]; then
    cd -- "$ivory_scripts" || return
else
    echo 'Carpeta QPython no disponible. Abre Guía y carpeta en la pantalla inicial.'
fi
python() {
    if [[ $PWD == "$HOME" && -d $ivory_scripts ]]; then cd -- "$ivory_scripts" || return; fi
    BASH_ENV= "$PREFIX/bin/ubuntu" --python "$@"
}
python3() { python "$@"; }
Python() { python "$@"; }
