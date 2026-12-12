<p align="center"><img src="assets/logo.png" width="92" alt="Logo de Termux 工V龱尺ㄚ㇌7"></p>

# Termux 工V龱尺ㄚ㇌7

**Terminal para Android ARM64 con Bash y Ubuntu 24.04 LTS.** Creada por **工V龱尺ㄚ㇌7**.

[![Android ARM64](https://github.com/Ivory37goku/ivory37-terminal/actions/workflows/android.yml/badge.svg)](https://github.com/Ivory37goku/ivory37-terminal/actions/workflows/android.yml)

La versión 1.18 incluye la imagen de Ubuntu en la APK. Puedes abrir una sesión de Linux sin descargar una distribución desde la terminal. La instalación utiliza el identificador `com.ivry37` y puede convivir con Termux oficial. Este proyecto es independiente de Termux y Canonical.

## Primer inicio

Necesitas Android 8 o posterior, procesador ARM64, el perfil principal de Android y WebView actualizado. Reserva al menos 1 GB libre y más espacio si vas a instalar paquetes de desarrollo.

1. Descarga [Termux-Ivory37-1.18.apk](https://github.com/Ivory37goku/ivory37-terminal/releases/download/v1.18/Termux-Ivory37-1.18.apk) y ábrela desde Descargas. Si Android lo pide, permite instalar desde esa fuente. Puedes revocar ese permiso después. Para actualizar desde la 1.17 firmada, espera a que termine APT y conserva la instalación.
2. En Android 11 o posterior, pulsa **Abrir ajustes** y activa **Acceso a todos los archivos** para Termux 工V龱尺ㄚ㇌7. En Android 8 a 10, pulsa **Autorizar** y concede el permiso de almacenamiento. Este acceso es obligatorio y permite que la app y tus scripts lean y modifiquen archivos compartidos fuera de QPython. Ejecuta solo scripts de confianza.
3. Vuelve a la guía. Se crea `/storage/emulated/0/qpython/scripts3` si falta y se comprueba que se puede listar la carpeta, crear un archivo temporal y borrarlo. Sin permiso o si falla la comprobación, la terminal queda bloqueada. La guía cuenta los archivos .py accesibles directamente en esa carpeta. Si el contador es cero, comprueba el nombre y la ubicación del script.
4. Pulsa **Instalar** para preparar Ubuntu y las herramientas que falten con conexión a internet. Mantén la app abierta hasta ver **Herramientas verificadas**. Si ya las tienes, pulsa **Terminal**.
5. La carpeta predeterminada es `/storage/emulated/0/qpython/scripts3`. Si tus archivos ya están ahí, pulsa **Terminal** y ejecuta `python Pipwolf.py` o `python3 nombre.py` directamente.
6. Para cambiar el inicio de Bash y Ubuntu, pulsa **Guía y carpeta → Elegir carpeta**, entra en el directorio de tu proyecto y pulsa **Usar esta carpeta**. Elige una subcarpeta local con lectura y escritura desde Almacenamiento interno o una tarjeta SD compatible. Los proveedores de nube y las carpetas privadas de otras aplicaciones no ofrecen una ruta local utilizable por Python.
7. Abre una nueva sesión. La app recuerda tu elección y trabaja en la carpeta original con los módulos, datos y subcarpetas que contiene. No copia ni mueve archivos. Usa `pwd` para comprobar la ubicación y `ls` para listar archivos. **Volver a qpython/scripts3** restablece la ruta inicial.

Escribe `ubuntu` desde Bash para abrir Linux. Con `exit` vuelves a Bash. Los archivos de Ubuntu se conservan entre sesiones. Haz una copia de seguridad antes de borrar los datos o desinstalar la app.

> **Firma de prueba.** Actions genera una clave efímera en cada ejecución. Una APK firmada con otra clave no puede actualizar tu instalación. Si ya tienes Termux 工V龱尺ㄚ㇌7, conserva tu instalación hasta disponer de una actualización firmada con tu misma clave.

## Python y pip

Al entrar en Ubuntu o ejecutar Python desde Bash, la app prepara automáticamente un entorno virtual persistente en `/opt/ivory-python`. Usa los paquetes de Ubuntu como base y guarda las nuevas instalaciones en el entorno virtual. Conserva la protección del Python de Ubuntu. Si aún no tienes pip, usa **Instalar herramientas que faltan**.

Puedes comprobar el intérprete e instalar una dependencia directamente desde la terminal.

```bash
python -c "import sys; print(sys.prefix)"
python -m pip install requests
python -c "import requests; print(requests.__version__)"
```

El primer comando debe mostrar `/opt/ivory-python`. Los scripts que invocan la ruta absoluta `/usr/bin/python3` usan el Python del sistema. Para instalar dependencias desde un script, utiliza `sys.executable` con `-m pip`. Las bibliotecas exclusivas de Windows y algunos paquetes nativos pueden ser incompatibles con Ubuntu ARM64.

## Seguimiento automático en la versión 1.18

Al abrir la terminal completa, el monitor consulta cada tres segundos los bloqueos de APT y dpkg en Ubuntu. Muestra el PID y el último paquete que aparece en el registro. Tras tres lecturas sin bloqueos envía un aviso silencioso si Android permite las notificaciones. Comprueba el resultado en la consola porque una operación fallida también libera los bloqueos. El seguimiento dura mientras la sesión completa siga abierta. Las tareas muy breves pueden pasar entre dos lecturas.

**Instalar herramientas que faltan** inicia Ubuntu. Si dpkg marca paquetes para reinstalación, descarga con APT las mismas versiones y las vuelve a desempaquetar. Si la descarga falla, la preparación se detiene. Después retoma las configuraciones interrumpidas mediante `dpkg --force-confold --configure -a`. Esto puede completar paquetes de una instalación anterior. Si hay dependencias pendientes, intenta repararlas con APT sin autorizar eliminaciones. El botón consulta el estado de Git, curl, wget, nano, Python 3, pip, Node.js, npm y build-essential, y solicita únicamente los paquetes pendientes con sus dependencias. Si ya están instalados se omite la descarga de índices. Desde Bash puedes iniciar el mismo proceso con `ubuntu --tools`. El aviso verde requiere que se hayan verificado los paquetes y ejecutables y que `dpkg --audit` no informe de incidencias. Si falla, el aviso rojo remite al resultado en la consola. Al terminar se abre la consola de Ubuntu. No cierres la app ni instales una actualización de Android mientras trabaja APT.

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

El resultado es `Termux-Ivory37-1.18.apk`. El script genera una clave local de desarrollo en `private.jks` si falta. No publiques esa clave. Para repetir la compilación local con la misma firma, consérvala en un lugar privado. La contraseña de prueba que contiene el script no sirve para producción.

## Arquitectura

- `Launcher.java` y `Bootstrap.java` preparan la consola básica, los archivos y las migraciones.
- `Main.java`, `pty.rs` y `assets/index.html` conectan el pseudoterminal Rust con xterm.js a través de JNI y WebView.
- `SessionService.java` mantiene la notificación de sesión.
- `assets/ubuntu`, `resolver.c` y `runtime/` preparan PRoot, la red y el sistema invitado.
- `prepare.py` e `ivory-dpkg` adaptan las rutas del entorno base al identificador de la app.

## Estado y derechos

Se han comprobado el arranque de Ubuntu y la descarga de índices en un móvil ARM64. La compatibilidad con otros dispositivos, kernels y paquetes puede variar. PRoot no concede acceso root al teléfono ni aísla código no confiable. El proyecto usa target SDK 28 y requiere revisión antes de distribuirse en Google Play.

Consulta [componentes y licencias](NOTICE.md) y [seguridad](SECURITY.md).
