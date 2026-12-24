# Ivory37 1.26 · Android ARM64

Descomprime el ZIP e instala Termux-Ivory37-1.26.apk encima de la versión de prueba 1.25. Haz antes una copia del proyecto fuera de la aplicación. La firma de las ediciones públicas puede ser distinta. En la pantalla inicial, usa Instalar herramientas para incorporar el cliente OpenSSH a Ubuntu.

## Terminal

- Abre varias pestañas con + y elige ⋯ → Dividir vista. El panel superior muestra la salida reciente de la siguiente pestaña. Toca su título para cambiar el control. Solo una recibe entradas a la vez. La vista secundaria reconstruye los últimos 32 KiB y puede perder formato en aplicaciones a pantalla completa.
- Recursos representa la CPU del proceso de terminal y la memoria del dispositivo. No suma todos los hijos de Ubuntu. El tiempo de inicio llega hasta la conexión con la terminal, antes de que Ubuntu termine de arrancar. Modo ligero reduce el historial visible, las actualizaciones y el parpadeo.
- En Aspecto elige Matrix, Cyberpunk, Dracula o Nord. Puedes seleccionar una imagen, graduar su opacidad y retirarla. La imagen se guarda reducida en el almacenamiento local de la vista. Cambia la fuente pulsando Sistema, JetBrains Mono o Fira Code.
- Ctrl+Mayús con T, F, C o V abre una pestaña, busca, copia o pega. El ratón utiliza el soporte de xterm y Android WebView.
- SSH / SFTP inserta un comando de Ubuntu. Comprueba el servidor y su huella antes de continuar. Servidor local prepara Python en 127.0.0.1, puerto 8000. Usa una carpeta sin datos privados y confirma con Intro. Ver web abre el navegador y Ctrl+C termina el servidor.
- Caché usa las herramientas de pip y APT. Revisa cada comando antes de pulsar Intro. La limpieza de temporales pregunta por cada archivo.
- Asistente IA admite OpenAI, Claude y Gemini. Necesitas una clave propia y cuota disponible. Solo envía la consulta al pulsar Enviar. Pega el fragmento o error que quieras explicar o pide un comando. No pegues secretos. Puedes cambiar el identificador de modelo si tu cuenta usa otro. La app no guarda la clave en preferencias ni ejecuta respuestas.

## Archivos y copias

- Abre un archivo desde Explorar y elige CodeMirror. Incluye líneas, plegado, sangría y búsqueda. La opción Recuperar aparece al reabrir el archivo con un borrador o una copia previa. Los borradores se guardan en privado tras una breve pausa. Límite de 256 KiB por archivo. Sigue disponible el editor sencillo.
- En un .py elige Depurar con pdb. Confirma la orden en la terminal y usa b 10 para detenerte en la línea 10, c para continuar, n para avanzar y q para salir. Abre requirements.txt para preparar la instalación. Comprueba antes que confías en las dependencias y que estás en el entorno deseado.
- Organiza proyectos en carpetas. El widget compartido apunta al último script elegido y requiere confirmar en la terminal. La ejecución programada usa una sola copia de Python por entrada estándar con -I. No tiene entrada interactiva ni el contexto normal de __file__. Accede a los permisos de la app. Programa únicamente código de confianza. Android puede retrasar o cancelar la ejecución. No sobrevive a reinicios. Consulta el estado en Tarea Python programada.
- Papelera restaura en la raíz y no sobrescribe archivos. La copia privada diaria es opcional, se actualiza al abrir Archivos y conserva una versión por proyecto. Incluye archivos ocultos y papelera. No incluye Ubuntu ni borradores. Mantén además un ZIP externo.
- El bloqueo de interfaz requiere biometría en Android 9 o una credencial compatible a partir de Android 10. No cifra las carpetas compartidas ni detiene las tareas de fondo. Verifica primero que tienes acceso al desbloqueo del sistema.
- Comprobar firma de APK descargada compara paquete y certificado con los instalados. Android realiza la verificación final al instalar. No desinstales la aplicación si detectas una firma distinta.

## Alcance de las pruebas

La APK usa las bibliotecas nativas e imágenes de la 1.25 con recursos y clases Java recompilados. Se comprobaron la firma, el ZIP, comandos y la interfaz con un puente Android simulado. Falta validar en Android físico las funciones nativas y las conexiones a proveedores. Las claves de firma no se incluyen en el código fuente.
