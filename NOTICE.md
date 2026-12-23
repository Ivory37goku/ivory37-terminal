# Componentes y derechos

Autor del proyecto Ivory37 Terminal · 工V龱尺ㄚ㇌7

El código propio se publica para consulta sin una licencia adicional de redistribución. Los componentes de terceros conservan sus licencias. La publicación del repositorio no otorga derechos sobre nombres, personajes o ilustraciones de terceros.

| Componente | Referencia |
| --- | --- |
| xterm.js, addon-fit y addon-search | [xterm.js](https://github.com/xtermjs/xterm.js), MIT. Las licencias se copian al APK |
| PRoot y libandroid-shmem | [Referencias exactas](assets/ORIGEN.txt) y [licencias](assets/UBUNTU-RUNTIME-LICENSES.txt) |
| talloc | [Samba](https://talloc.samba.org/), versión 2.4.2, LGPL v3 o posterior |
| Entorno de paquetes | [Termux Packages](https://github.com/termux/termux-packages), licencias por paquete |
| Ubuntu 24.04.1 ARM64 | [Imagen de proot-distro](https://github.com/termux/proot-distro/releases/tag/v4.18.0), licencias en /usr/share/doc de Ubuntu |

Los scripts fijan las revisiones del motor y verifican los archivos descargados con SHA-256. Los cambios locales a PRoot están en runtime/android.patch. Antes de redistribuir un binario revisa las obligaciones de entregar el código fuente correspondiente de cada componente y los derechos de uso del logo.

## Fuentes y reconstrucción del entorno distribuido

- [PRoot](https://github.com/termux/proot/tree/313522956f1b189a231ae26e06b345c323eb8f44) se compila con los cambios de [runtime/android.patch](runtime/android.patch). El código de PRoot se ofrece bajo GPL v2 o posterior.
- [libandroid-shmem](https://github.com/termux/libandroid-shmem/tree/7f0bd7e25dbdd146265aff7c6a890029e374622d) usa la licencia BSD incluida en los avisos del entorno.
- [talloc 2.4.2](https://deb.debian.org/debian/pool/main/t/talloc/talloc_2.4.2.orig.tar.gz) se enlaza estáticamente con PRoot. Los avisos LGPL v3 y los de PRoot están en [assets/UBUNTU-RUNTIME-LICENSES.txt](assets/UBUNTU-RUNTIME-LICENSES.txt). Dentro del entorno base se incluye la GPL v3 en `$PREFIX/share/LICENSES/GPL-3.0.txt`. Consulta también la [GPL v3](https://www.gnu.org/licenses/gpl-3.0.txt) y la [LGPL v3](https://www.gnu.org/licenses/lgpl-3.0.txt).
- [runtime/build.sh](runtime/build.sh) obtiene las revisiones fijadas y verifica la suma de talloc. [runtime/compile.sh](runtime/compile.sh) crea los archivos estáticos y enlaza el ejecutable. Para reenlazar con una variante propia, conserva la verificación de la descarga original, aplica tus cambios al código de talloc tras extraerlo en ese script y vuelve a compilar en un directorio de trabajo limpio siguiendo el README.
- El [bootstrap original](https://github.com/termux/termux-packages/releases/tag/bootstrap-2026.02.12-r1%2Bapt.android-7) se adapta con [prepare.py](prepare.py). [ivory-dpkg](ivory-dpkg) adapta las rutas de los paquetes que se instalan en el entorno base. Los registros MD5 son metadatos de dpkg para comprobar archivos ya adaptados. La autenticidad de las descargas se comprueba por separado. Estas adaptaciones no cambian los paquetes de Ubuntu.
- Las versiones instaladas y los avisos por paquete se pueden consultar en `$PREFIX/var/lib/dpkg/status` y `$PREFIX/share/doc` para el entorno base, y en `/var/lib/dpkg/status` y `/usr/share/doc` para Ubuntu.

Antes de cada distribución, conserva y proporciona las fuentes correspondientes a los binarios de esa versión según sus licencias, incluidos los cambios y materiales necesarios para reconstruirlos y reenlazarlos. Comprueba los avisos y los derechos de marca e imagen por separado. Este inventario describe la procedencia y el proceso de compilación, y no acredita por sí solo el cumplimiento de todas las obligaciones de distribución.
