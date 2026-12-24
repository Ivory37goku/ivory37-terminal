# Ivory37 1.28 · Modo fácil

## Instalar y empezar

1. Guarda una copia externa del proyecto. La APK para Android ARM64 tiene la misma firma que la 1.27 de este chat. Si Android detecta otra firma, conserva tus datos y evita desinstalar.
2. Instala la APK directamente o abre la que hay dentro del ZIP. No necesitas descargar las dos.
3. Pulsa Modo fácil. Si Doctor indica que falta Python, usa Preparar o reparar herramientas con Internet. Si ya hay una terminal activa, escribe ubuntu --tools desde Bash. No interrumpas APT.
4. En Inicio, importa un archivo .py o ZIP de confianza. También puedes compartir archivos compatibles desde Android. Los ZIP se restauran en una carpeta nueva. Las importaciones se revisan antes de ejecutar.
5. Pulsa Scripts y elige un programa. Se da prioridad al último utilizado, los favoritos y nombres habituales como main.py. El buscador muestra hasta 150 coincidencias. Si no encuentras un archivo, abre Archivos y editor.
6. Si necesitas introducir texto durante la ejecución elige Con teclado. Para el resto pulsa Ejecutar y confirma. Los argumentos opcionales del modo fácil se escriben uno por línea.

## Qué hace cada panel

**Scripts.** El análisis de Python comprueba sintaxis y busca importaciones directas. No ejecuta el archivo. Puede pasar por alto dependencias dinámicas o incluir importaciones opcionales. Un paquete detectado no garantiza que funcione en este móvil. Los módulos desconocidos se dejan para revisión. Instalar detectados usa una lista concreta de equivalencias y requiere confirmación. Revisa siempre los requisitos de terceros.

**Salida.** Muestra la salida reciente de una tarea del modo fácil, con duración, detención y repetición. Para salida muy extensa se conserva solo el tramo final. El historial local registra hasta 50 nombres, resultados y tiempos. Las comparaciones por nombre pueden agrupar scripts distintos si se llaman igual. Medir tiempos usa cProfile. Los errores habituales tienen una guía en español y, si se identifica el archivo, un acceso a la línea. Los subprocesos independientes pueden continuar al detener una tarea. Salir afecta a todas las sesiones.

**Paquetes.** Selecciona varios paquetes del catálogo. pip instala en el entorno de Ivory37. Ubuntu prepara una orden apt que debes confirmar en la terminal de Ubuntu. La disponibilidad depende del repositorio y de la arquitectura. No se actualizan todos los paquetes de forma automática.

**Doctor.** Comprueba archivos del entorno, espacio y temperatura de la batería si está disponible. Ejecuta pip check para detectar incompatibilidades. Ver versiones instaladas actualiza el inventario antes de exportar una copia.

**Laboratorio.** Incluye diez utilidades locales de datos y texto y 22 comandos para revisar antes de usar. El formateo de JSON usa JavaScript. Conserva el original si hay números de alta precisión. El comparador trabaja línea a línea. Revisa los cambios de comillas o rutas antes de copiarlos.

**Preferencias.** Ajusta el tamaño de los controles y el modo inicial. La opción de pantalla encendida se aplica a la ventana actual. La guía de errores funciona sin cuenta ni Internet.

## Copia portátil

Abre Doctor, actualiza el inventario y pulsa Copia portátil en Inicio. Selecciona una ubicación externa al proyecto. El ZIP sin cifrar conserva hasta 256 MiB de archivos del proyecto, incluidos ocultos y papelera, inventario de referencia, favoritos del modo fácil, modo inicial y tamaño de botones. No lo compartas sin revisar si incluye secretos. Importa el ZIP desde Inicio en el otro móvil y confirma las preferencias que quieras recuperar. No contiene Ubuntu, intérpretes, paquetes binarios, credenciales de firma, borradores privados, historial de comandos ni tareas programadas. El inventario no reinstala software.

## Alcance

Se recompilaron las clases Java, la interfaz y recursos, manteniendo las bibliotecas nativas e imágenes de 1.27. Se verificaron firma e integridad, la restauración, el analizador y la interfaz con un puente Android simulado en cuatro tamaños. Falta probar la actualización, los procesos, la instalación de paquetes, el intercambio entre aplicaciones y las notificaciones en un teléfono físico.

Las propuestas de escritorio gráfico y distribuciones múltiples, intérpretes alternativos, puente a sensores, plugins, sincronización entre dispositivos, compilación APK/EXE, edición visual, asistentes de voz, cifrado de copias, aislamiento por proyecto, gestor de descargas y automatizaciones avanzadas no forman parte de esta entrega. La terminal mantiene las funciones de 1.27.
