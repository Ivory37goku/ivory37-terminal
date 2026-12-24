# Termux Ivory37 1.25 · Android ARM64

La compilación de prueba usa el mismo certificado que la 1.24 distribuida en este chat. Conserva una copia de tu proyecto antes de actualizar. Si Android rechaza la firma, conserva la instalación y los datos. El certificado de una versión pública puede ser distinto.

## Prueba rápida

1. Abre Terminal y pulsa +. Prueba dos comandos distintos en T1 y T2 y desliza sobre la barra para cambiar. Se admiten cuatro sesiones. La salida reciente se reconstruye desde un búfer de 256 KiB por sesión. Mientras el servicio siga vivo se conservan las sesiones. Si muere, se recupera la disposición de pestañas y se abren consolas nuevas al seleccionarlas.
2. En la notificación, Detener envía Ctrl+C a la terminal seleccionada. Salir afecta a todas las sesiones. Una segunda pulsación durante la advertencia de APT fuerza la interrupción y puede dejar paquetes a medias.
3. En Herramientas, Procesos muestra tiempo acumulado de CPU y RAM por proceso visible, además de RAM y almacenamiento libres del dispositivo. Actualizar toma una nueva muestra. Detener solicita la terminación con SIGTERM.
4. En Archivos, crea una carpeta, copia un archivo, renómbralo y comprímelo. El selector de documentos permite usar Drive si está instalado. Las copias del proyecto excluyen Ubuntu, los paquetes y las preferencias.
5. En el editor Python prueba escribir pri y elegir print. Los colores básicos se limitan a 32 768 caracteres y 1500 coincidencias. Errores guarda hasta veinte tipos de error detectados, sin guardar la línea de código.
6. Si ya tenías Ubuntu, usa Instalar herramientas para añadir python3-venv. En Paquetes pip elige Crear entorno, introduce un nombre y revisa el comando antes de pulsar Intro en Ubuntu. PyPI se abre en el navegador.
7. Las comprobaciones diarias de versiones de GitHub se activan en Archivos y copias. Android pide confirmar la instalación. Una APK con firma diferente no actualiza la de prueba.

## Origen

Base de GitHub e3c583f, cierre de sesiones de la rama 1.23 y configuración de GitLab 4f6bb43 adaptada al nombre de la APK. Se han recompilado las clases Java y los recursos de Android, conservando las bibliotecas nativas e imágenes de la 1.24. Este código fuente no contiene claves de firma.
