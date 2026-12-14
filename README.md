<p align="center"><img src="assets/logo.png" width="92" alt="Logo de Termux 工V龱尺ㄚ㇌7"></p>

# Termux 工V龱尺ㄚ㇌7

**[Descargar la última versión estable](https://github.com/Ivory37goku/ivory37-terminal/releases/latest)** · [Todas las plataformas](https://creaciones.widelemon6.chatgpt.site/?app=ivory37-terminal)

**Terminal para Android ARM64 con Bash y Ubuntu 24.04 LTS.** Creada por **工V龱尺ㄚ㇌7**.

[![Android ARM64](https://github.com/Ivory37goku/ivory37-terminal/actions/workflows/android.yml/badge.svg)](https://github.com/Ivory37goku/ivory37-terminal/actions/workflows/android.yml)

La versión 1.22 incluye la imagen de Ubuntu en la APK. Puedes abrir una sesión de Linux sin descargar una distribución desde la terminal. La instalación utiliza el identificador `com.ivry37` y puede convivir con Termux oficial. Este proyecto es independiente de Termux y Canonical.

[Descargas en Creaciones](https://creaciones.widelemon6.chatgpt.site/?app=ivory37-terminal) · [APK 1.22 para Android ARM64](https://github.com/Ivory37goku/ivory37-terminal/releases/download/v1.22/Termux-Ivory37-1.22.apk)

## Descargas por plataforma · 1.22.0

[APK](https://github.com/Ivory37goku/ivory37-terminal/releases/download/v1.22/Termux-Ivory37-1.22.apk) · [EXE](https://github.com/Ivory37goku/ivory37-terminal/raw/refs/heads/main/descargas/ivory37-terminal-1.22.0-x64.exe) · [DEB](https://github.com/Ivory37goku/ivory37-terminal/raw/refs/heads/main/descargas/ivory37-terminal-1.22.0-x64.deb) · [RPM](https://github.com/Ivory37goku/ivory37-terminal/raw/refs/heads/main/descargas/ivory37-terminal-1.22.0-x64.rpm) · [AppImage](https://github.com/Ivory37goku/ivory37-terminal/raw/refs/heads/main/descargas/ivory37-terminal-1.22.0-x64.AppImage) · [Web instalable](https://ivory37goku.github.io/ivory37-terminal/)

El APK 1.22 conserva Ubuntu y Bash en Android ARM64. La edición portátil usa BashKit en Windows, Linux y web. El sistema de archivos virtual se reinicia al cerrar la sesión. Puedes guardar scripts en el dispositivo. Esta edición no instala Ubuntu ni permite administrar el sistema anfitrión.

En iPhone o iPad, abre la web en Safari y elige **Compartir → Añadir a pantalla de inicio**. En Linux x86-64, usa DEB para Debian o Ubuntu y RPM para Fedora. Para AppImage, activa el permiso de ejecución y abre el archivo. Los lanzadores portátiles de escritorio abren la aplicación en el navegador predeterminado mediante un servicio local limitado a 127.0.0.1. Necesitan un navegador moderno y, en Linux, xdg-open. Los EXE portátiles no llevan firma Authenticode.

[Sumas SHA-256 de los paquetes de esta carpeta](descargas/SHA256SUMS) · [Catálogo de versiones](descargas/catalogo.json) · [Compilación de escritorio](multiplataforma/README.md)

<img src="capturas/portatil.png" alt="Edición portátil con una operación de prueba" width="310">

## Terminal y herramientas

| Sesión de Bash | Menú de herramientas |
| --- | --- |
| <img src="capturas/terminal.jpg" width="290" alt="Consola Bash y teclas adicionales"> | <img src="capturas/terminal-menu.jpg" width="290" alt="Controles de Ubuntu, diagnóstico y archivos"> |

Capturas del frontal de la versión 1.22 en un navegador con una sesión simulada. En Android, abre el menú superior para cambiar de entorno, consultar el historial o ajustar el tamaño de las teclas.

## Primer inicio

Necesitas Android 8 o posterior, procesador ARM64, el perfil principal de Android y WebView actualizado. Reserva al menos 1 GB libre y más espacio si vas a instalar paquetes de desarrollo.

1. Descarga [Termux-Ivory37-1.22.apk](https://github.com/Ivory37goku/ivory37-terminal/releases/download/v1.22/Termux-Ivory37-1.22.apk) y ábrela desde Descargas. Si Android lo pide, permite instalar desde esa fuente. Puedes revocar ese permiso después. Para actualizar desde la 1.21 firmada, espera a que termine APT y conserva la instalación.
2. En Android 11 o posterior, pulsa **Abrir ajustes** y activa **Acceso a todos los archivos** para Termux 工V龱尺ㄚ㇌7. En Android 8 a 10, pulsa **Autorizar** y concede el permiso de almacenamiento. Este acceso es obligatorio y permite que la app y tus scripts lean y modifiquen archivos compartidos fuera de QPython. Ejecuta solo scripts de confianza.
3. Vuelve a la guía. Se crea `/storage/emulated/0/qpython/scripts3` si falta y se comprueba que se puede listar la carpeta, crear un archivo temporal y borrarlo. Sin permiso o si falla la comprobación, la terminal queda bloqueada. La guía cuenta los archivos .py accesibles directamente en esa carpeta. Si el contador es cero, comprueba el nombre y la ubicación del script.
4. Pulsa **Instalar** para preparar Ubuntu y las herramientas que falten con conexión a internet. Mantén la app abierta hasta ver **Herramientas verificadas**. Si ya las tienes, pulsa **Terminal**.
5. La carpeta predeterminada es `/storage/emulated/0/qpython/scripts3`. Si tus archivos ya están ahí, pulsa **Terminal** y ejecuta `python Pipwolf.py` o `python3 nombre.py` directamente.
6. Para cambiar el inicio de Bash y Ubuntu, pulsa **Guía y carpeta → Elegir carpeta**, entra en el directorio de tu proyecto y pulsa **Usar esta carpeta**. Elige una subcarpeta local con lectura y escritura desde Almacenamiento interno o una tarjeta SD compatible. Los proveedores de nube y las carpetas privadas de otras aplicaciones no ofrecen una ruta local utilizable por Python.
7. Abre una nueva sesión. La app recuerda tu elección y trabaja en la carpeta original con los módulos, datos y subcarpetas que contiene. No copia ni mueve archivos. Usa `pwd` para comprobar la ubicación y `ls` para listar archivos. **Volver a qpython/scripts3** restablece la ruta inicial.

Ubuntu se abre directamente en las sesiones nuevas. Con `exit` vuelves a Bash. Los archivos de Ubuntu se conservan entre sesiones. Haz una copia de seguridad antes de borrar los datos o desinstalar la app.

> **Firma de prueba.** Actions genera una clave efímera en cada ejecución. Una APK firmada con otra clave no puede actualizar tu instalación. Si ya tienes Termux 工V龱尺ㄚ㇌7, conserva tu instalación hasta disponer de una actualización firmada con tu misma clave.

## Novedades de la 1.22

Al abrir la aplicación después de completar la guía, el lanzador entra en Ubuntu si la carpeta y los permisos están disponibles. Si ya hay una sesión activa se recupera tal como está. Cada sesión nueva usa la carpeta seleccionada, por defecto `/storage/emulated/0/qpython/scripts3`.

- Con las herramientas instaladas puedes escribir directamente `Python Pipwolf.py` si ese archivo está en tu carpeta.
- Para pasar a Bash escribe `exit` o pulsa **⋯ → Volver a Bash** e Intro. Desde Bash vuelve con `Ubuntu`.
- Si Ubuntu falla al arrancar, queda disponible Bash para diagnóstico. Para volver al lanzador y cambiar la carpeta, termina los procesos y usa **Atrás → Cerrar sesión**.

Actualiza sobre la 1.21 de distribución sin desinstalar. Espera a que termine APT y cierra las sesiones antes de actualizar. Usa la APK de esta publicación, firmada con la clave original.

## Novedades de la 1.21

- **Ubuntu** abre una sesión preparada con una sola llamada a PRoot. Las comprobaciones de versión y arquitectura siguen disponibles con `Ubuntu --check`.
- **Menú ⋯**. Historial activa la búsqueda inversa de Bash. Scripts .py prepara una lista de la carpeta actual. Diagnóstico comprueba espacio y dependencias según la consola. Revisa el comando y pulsa Intro para ejecutarlo.
- **Python3** funciona también con mayúscula. Desde Bash, si el nombre del archivo solo difiere en mayúsculas, se sugieren coincidencias sin ejecutar otro archivo.
- **Salida y sesiones**. Bloques de hasta 64 KiB, menos llamadas al cambiar el tamaño y menos actualizaciones repetidas de la notificación.
- **Monitor APT**. Tras cinco comprobaciones tranquilas pasa de 3 a 12 segundos entre consultas. Las operaciones manuales breves pueden terminar entre consultas. Se vuelven a comprobar los bloqueos al cerrar.

Para actualizar desde la 1.21 firmada espera a que termine APT, cierra las sesiones y abre la APK de esta publicación sin desinstalar. Evita las APK de prueba de Actions porque usan otra firma.

## Novedades de la 1.20

- Desde Bash se aceptan `Ubuntu` y `ubuntu`, incluidas sus opciones. Dentro del entorno virtual funcionan `Python`, `python` y `python3`.
- Al volver a la app se evita reescribir la configuración DNS si sigue igual. Las aperturas consecutivas de Ubuntu y Python reutilizan las direcciones durante un máximo de 60 segundos. `Ubuntu --check` fuerza la actualización.
- La terminal procesa la salida en bloques, agrupa cambios de tamaño por fotograma y evita tareas vacías al terminar de mostrar texto.
- Abrir Ubuntu ya no borra el registro anterior. En Bash usa **Ver registro** para consultar herramientas y diagnósticos. En Ubuntu usa **Registro APT** para ver las últimas líneas de APT o dpkg. Pulsa Intro para ejecutar el comando.
- Si falta acceso a una carpeta personalizada, Bash indica la ruta afectada.

Para actualizar desde la 1.19 de distribución, espera a que termine APT, cierra las sesiones y abre la APK sin desinstalar. La actualización conserva el identificador de aplicación y la firma. Los artefactos de prueba de Actions llevan otra firma.

## Novedades de la 1.19

- La terminal completa mantiene su sesión en un servicio. Pulsa Atrás y elige **Segundo plano**. Vuelve desde la notificación. Conserva hasta 256 KiB de salida reciente para reconstruir la vista. Android puede terminar el proceso y la sesión no sobrevive a un reinicio o cierre forzoso.
- Cada sesión conserva su carpeta. Si cambias de proyecto, termina la sesión anterior y abre otra. Desde Bash, Python rechaza una ruta de trabajo fuera del proyecto en lugar de abrir un archivo homónimo.
- **Archivos, copias y soporte** permite explorar el proyecto configurado, leer texto y guardar o restaurar ZIP. El límite es de 256 MiB sin comprimir y 10 000 entradas. Las copias incluyen archivos ocultos, están sin cifrar y no incluyen Ubuntu. Guarda la copia fuera de la carpeta original y evita editar durante la copia. La restauración crea una carpeta nueva. Elígela en la guía para usarla.
- Para compartir un error, abre **Último error de instalación** y revisa el texto antes de enviarlo. La app muestra hasta 16 KiB del registro. Elimina datos personales y credenciales.
- La búsqueda manual de versiones consulta GitHub. Puedes activar la consulta diaria al abrir la app. Descarga e instalación quedan bajo tu control.
- El menú **⋯** ofrece tres temas, dos estilos de letra, zoom y altura de teclas. **Revisar pip** prepara un comando que puedes revisar antes de pulsar Intro.

## Python y pip

Al entrar en Ubuntu o ejecutar Python desde Bash, la app prepara automáticamente un entorno virtual persistente en `/opt/ivory-python`. Usa los paquetes de Ubuntu como base y guarda las nuevas instalaciones en el entorno virtual. Conserva la protección del Python de Ubuntu. Si aún no tienes pip, usa **Instalar herramientas que faltan**.

Puedes comprobar el intérprete e instalar una dependencia directamente desde la terminal.

```bash
python -c "import sys; print(sys.prefix)"
python -m pip install requests
python -c "import requests; print(requests.__version__)"
```

El primer comando debe mostrar `/opt/ivory-python`. Los scripts que invocan la ruta absoluta `/usr/bin/python3` usan el Python del sistema. Para instalar dependencias desde un script, utiliza `sys.executable` con `-m pip`. Las bibliotecas exclusivas de Windows y algunos paquetes nativos pueden ser incompatibles con Ubuntu ARM64.

## Seguimiento automático en la versión 1.22

Al abrir la terminal completa, el monitor consulta cada tres segundos durante la actividad y cada doce en reposo los bloqueos de APT y dpkg en Ubuntu. Muestra el PID y el último paquete que aparece en el registro. Tras tres lecturas sin bloqueos envía un aviso silencioso si Android permite las notificaciones. Comprueba el resultado en la consola porque una operación fallida también libera los bloqueos. El seguimiento dura mientras la sesión completa siga abierta. Las tareas muy breves pueden pasar entre dos lecturas.

**Instalar herramientas que faltan** inicia Ubuntu. Si dpkg marca paquetes para reinstalación, descarga con APT las mismas versiones y las vuelve a desempaquetar. Si la descarga falla, la preparación se detiene. Después retoma las configuraciones interrumpidas mediante `dpkg --force-confold --configure -a`. Esto puede completar paquetes de una instalación anterior. Si hay dependencias pendientes, intenta repararlas con APT sin autorizar eliminaciones. El botón consulta el estado de Git, curl, wget, nano, Python 3, pip, Node.js, npm y build-essential, y solicita únicamente los paquetes pendientes con sus dependencias. Si ya están instalados se omite la descarga de índices. Desde Bash puedes iniciar el mismo proceso con `ubuntu --tools`. El aviso verde requiere verificar paquetes, ejecutables, dpkg y el funcionamiento de pip en el entorno virtual. Para comprobar conflictos entre paquetes Python usa `ubuntu --pip-check` desde Bash. Esta prueba no instala las dependencias del proyecto. Si falla, el aviso rojo remite al resultado en la consola. Si todo va bien se abre la consola de Ubuntu. Si falla, se guarda el último error en `~/ivory-ubuntu-error.log` de Bash. No cierres la app ni instales una actualización de Android mientras trabaja APT.

## Controles

| Control | Función |
| --- | --- |
| CTRL y ALT | Modifican la siguiente tecla |
| ^C | Interrumpe el comando en primer plano |
| ⋮⋮ | Despliega teclas adicionales |
| ⋯ | Tamaño de letra, portapapeles y herramientas de Ubuntu |
| Indicador verde o naranja | Bash o Ubuntu |

Los accesos del menú escriben el comando en la terminal. Revísalo y pulsa Intro para ejecutarlo.

## Diagnóstico

Desde Bash, `ubuntu --check` comprueba la instalación y `ubuntu --update` actualiza los índices. Consulta las últimas líneas con `tail -n 25 ~/ivory-ubuntu.log`. Si cambias de red, vuelve a abrir la terminal para renovar la información DNS.

Si APT muestra `Waiting for cache lock`, puede haber otra instalación en marcha. Dentro de Ubuntu usa `tail -n 10 /var/log/apt/term.log` para observarla. Evita borrar los archivos de bloqueo o iniciar otra instalación en paralelo.

## Compilar en Linux x86_64

Instala Git, Bash, Make, binutils, curl, zip, Python 3, Node.js 22 con npm, JDK 17, Rust estable con rustup y las herramientas de línea de comandos de Android. Define `ANDROID_HOME` con la ruta del SDK.

```bash
git clone https://github.com/Ivory37goku/ivory37-terminal.git
cd ivory37-terminal
rustup target add aarch64-linux-android
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platforms;android-35" "build-tools;35.0.0" "ndk;27.2.12479018"
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/27.2.12479018"
export BT="$ANDROID_HOME/build-tools/35.0.0"
export PLATFORM="$ANDROID_HOME/platforms/android-35"
bash build.sh
bash tests/check.sh
```

El resultado es `Termux-Ivory37-1.22.apk`. El script genera una clave local de desarrollo en `private.jks` si falta. No publiques esa clave. Para repetir la compilación local con la misma firma, consérvala en un lugar privado. La contraseña de prueba que contiene el script no sirve para producción. Solo después de firmar con la clave de distribución, verifica el certificado con `bash tests/verify-release.sh Termux-Ivory37-1.22.apk`. El artefacto de prueba de Actions no sirve para actualizar la app instalada.

## Arquitectura

- `Launcher.java` y `Bootstrap.java` preparan la consola básica, los archivos y las migraciones.
- `Main.java`, `pty.rs` y `assets/index.html` conectan el pseudoterminal Rust con xterm.js a través de JNI y WebView.
- `SessionService.java` mantiene el PTY, la salida reciente, el monitor y la notificación de la terminal completa.
- `assets/ubuntu`, `resolver.c` y `runtime/` preparan PRoot, la red y el sistema invitado.
- `prepare.py` e `ivory-dpkg` adaptan las rutas del entorno base al identificador de la app.

## Estado y derechos

Se han comprobado el arranque de Ubuntu y la descarga de índices en un móvil ARM64. La compatibilidad con otros dispositivos, kernels y paquetes puede variar. PRoot no concede acceso root al teléfono ni aísla código no confiable. El proyecto usa target SDK 28 y requiere revisión antes de distribuirse en Google Play.

Consulta [componentes y licencias](NOTICE.md) y [seguridad](SECURITY.md).
