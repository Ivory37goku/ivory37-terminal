<p align="center"><img src="assets/logo.png" width="88" alt="Logotipo de Termux Ivory37"></p>

# Termux Ivory37

Terminal para Android ARM64 con Bash y Ubuntu 24.04 LTS. También ofrece una edición portátil para Windows, Linux y navegador.

## Descargas

**[APK Android ARM64 · 1.28.5](https://github.com/Ivory37goku/ivory37-terminal/releases/download/v1.28.5/Termux-Ivory37-1.28.5.apk)** — última edición para Android, con iconos unificados y modo fácil.

### Escritorio y navegador

<!-- inicio estable -->
**[Versión de escritorio · v1.22.1](https://github.com/Ivory37goku/ivory37-terminal/releases/tag/v1.22.1)**

[APK Android ARM64](https://github.com/Ivory37goku/ivory37-terminal/releases/download/v1.22.1/Termux-Ivory37-1.22.apk) · [EXE Windows x64](https://github.com/Ivory37goku/ivory37-terminal/releases/download/v1.22.1/ivory37-terminal-1.22.1-x64.exe) · [DEB](https://github.com/Ivory37goku/ivory37-terminal/releases/download/v1.22.1/ivory37-terminal-1.22.1-x64.deb) · [RPM](https://github.com/Ivory37goku/ivory37-terminal/releases/download/v1.22.1/ivory37-terminal-1.22.1-x64.rpm) · [AppImage](https://github.com/Ivory37goku/ivory37-terminal/releases/download/v1.22.1/ivory37-terminal-1.22.1-x64.AppImage)
<!-- fin estable -->

Las ediciones de escritorio siguen en la 1.22.1; la 1.28.5 es, por ahora, solo para Android.

[Edición web](https://ivory37goku.github.io/ivory37-terminal/) · [Ficha de descargas en Creaciones](https://creaciones.widelemon6.chatgpt.site/?app=ivory37-terminal) · [SHA-256](descargas/SHA256SUMS)

## Funciones

- Bash con consola interactiva y teclado de teclas adicionales.
- Ubuntu 24.04 LTS en Android mediante PRoot; la imagen de Ubuntu está incluida en la APK.
- Selección de la carpeta de trabajo, historial de comandos y herramientas de diagnóstico.
- Búsqueda en la salida, lista de enlaces, comandos guardados y copia de toda la sesión.
- Seis temas, tamaño de texto con dos dedos y teclas que se repiten al mantenerlas pulsadas.
- Explorador con editor de texto y ejecución de scripts de Python, Bash y Node.js.
- Sesiones que mantienen el proceso mientras la aplicación Android permanece en segundo plano.
- Edición portátil BashKit para Windows, Linux y navegador.

La sesión portátil usa un sistema de archivos virtual que se reinicia al cerrarla. Guarda los scripts en el dispositivo si quieres conservarlos entre sesiones. La edición portátil no instala Ubuntu ni administra el sistema anfitrión.

## Android

Se requiere Android 8 o posterior y un dispositivo ARM64. Reserva espacio libre suficiente para Ubuntu y los paquetes que instales. La aplicación puede solicitar acceso a archivos para trabajar con scripts guardados en el almacenamiento compartido.

1. Descarga la APK desde el bloque de enlaces y ábrela desde Descargas.
2. Si Android lo solicita, permite temporalmente la instalación desde esa fuente.
3. Concede el permiso de archivos cuando la aplicación lo pida y selecciona la carpeta de trabajo.
4. Pulsa **Instalar** para preparar las herramientas o **Terminal** si ya están listas.

Ubuntu y los paquetes que instales ocupan almacenamiento local. Haz una copia de seguridad de tus scripts antes de borrar los datos o desinstalar la aplicación. Android solo permite actualizar una instalación cuando la firma de la nueva APK coincide con la instalada.

## Windows y Linux

Descarga el EXE para Windows x64. En Linux x64, instala el DEB en Debian, Ubuntu o Mint, el RPM en Fedora o abre el AppImage después de concederle permiso de ejecución. La aplicación de escritorio incluye su propia ventana.

## Compilar

Para crear la APK en Linux x86-64 necesitas Git, Bash, Make, binutils, curl, zip, Python 3, Node.js 22, JDK 17, Rust estable y Android SDK con NDK. Define `ANDROID_HOME` antes de compilar.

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

La compilación local puede crear una clave de desarrollo. Consérvala fuera del repositorio y no la uses como clave de distribución. Consulta [componentes y licencias](NOTICE.md) y [seguridad](SECURITY.md).
