<p align="center"><img src="assets/logo.png" width="92" alt="Logo de Ivory37"></p>

# Ivory37 Terminal

**Terminal para Android ARM64 con Bash y Ubuntu 24.04 LTS.** Creada por **工V龱尺ㄚ㇌7**.

[![Android ARM64](https://github.com/Ivory37goku/ivory37-terminal/actions/workflows/android.yml/badge.svg)](https://github.com/Ivory37goku/ivory37-terminal/actions/workflows/android.yml)

La versión 1.11 incluye la imagen de Ubuntu en la APK. Puedes abrir una sesión de Linux sin descargar una distribución desde la terminal. La instalación utiliza el identificador `com.ivry37` y puede convivir con Termux oficial. Este proyecto es independiente de Termux y Canonical.

## Primer inicio

Necesitas Android 8 o posterior, procesador ARM64, el perfil principal de Android y WebView actualizado. Reserva al menos 1 GB libre y más espacio si vas a instalar paquetes de desarrollo.

1. Descarga el artefacto **Ivory37-ARM64** de una compilación correcta en [Actions](https://github.com/Ivory37goku/ivory37-terminal/actions). GitHub requiere iniciar sesión. Extrae el ZIP e instala la APK.
2. Abre la app y espera a que se prepare Bash. Acepta las notificaciones si quieres volver a la sesión desde la barra de estado.
3. Pulsa **Abrir terminal completa**, escribe `ubuntu` y pulsa Intro. Mantén la aplicación abierta durante la primera extracción.
4. Cuando aparezca `root@localhost`, comprueba el entorno y actualiza los índices con conexión a internet.

```bash
cat /etc/os-release
dpkg --print-architecture
apt update
```

Con `exit` vuelves a Bash. Los archivos de Ubuntu se conservan entre sesiones. Haz una copia de seguridad antes de borrar los datos o desinstalar la app.

> **Firma de prueba.** Actions genera una clave efímera en cada ejecución. Una APK firmada con otra clave no puede actualizar tu instalación. Si ya tienes Ivory37, conserva tu instalación hasta disponer de una actualización firmada con tu misma clave.

## Seguimiento automático en la versión 1.11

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

El resultado es `Ivory37-Solo-1.11.apk`. El script genera una clave local de desarrollo en `private.jks` si falta. No publiques esa clave. Para repetir la compilación local con la misma firma, consérvala en un lugar privado. La contraseña de prueba que contiene el script no sirve para producción.

## Arquitectura

- `Launcher.java` y `Bootstrap.java` preparan la consola básica, los archivos y las migraciones.
- `Main.java`, `pty.rs` y `assets/index.html` conectan el pseudoterminal Rust con xterm.js a través de JNI y WebView.
- `SessionService.java` mantiene la notificación de sesión.
- `assets/ubuntu`, `resolver.c` y `runtime/` preparan PRoot, la red y el sistema invitado.
- `prepare.py` e `ivory-dpkg` adaptan las rutas del entorno base al identificador de la app.

## Estado y derechos

Se han comprobado el arranque de Ubuntu y la descarga de índices en un móvil ARM64. La compatibilidad con otros dispositivos, kernels y paquetes puede variar. PRoot no concede acceso root al teléfono ni aísla código no confiable. El proyecto usa target SDK 28 y requiere revisión antes de distribuirse en Google Play.

Consulta [componentes y licencias](NOTICE.md) y [seguridad](SECURITY.md).
