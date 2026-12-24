# Ivory37 1.27 · Guía rápida

Instala la APK de prueba sobre la 1.26 de este chat. Si usas el ZIP, extrae primero el archivo APK. Guarda antes una copia de tu proyecto en otra ubicación. Si la firma no coincide, conserva la instalación y sus datos.

## Archivos y proyectos

- En Archivos, busca por nombre o contenido. Toca una coincidencia para abrir su línea. La búsqueda trata el texto como literal, sin distinguir entre mayúsculas y minúsculas.
- Se omiten enlaces simbólicos, papelera, .git, node_modules, .venv y __pycache__. La búsqueda en contenido lee archivos UTF-8 de hasta 256 KiB. Hay límites de 150 resultados, 10 000 entradas y 32 MiB de lectura.
- Recientes muestra hasta 25 archivos abiertos en CodeMirror. Añade o quita favoritos en el menú de cada archivo.
- Pulsa Desde plantilla para crear un archivo de Python, JSON desde Python, pruebas, argumentos, HTML, Bash, Markdown o JavaScript. Puedes cambiar el nombre antes de crearlo.

## CodeMirror

Pulsa ••• para ver funciones y clases, navegar a una línea, plegar, comentar, duplicar, mover, sangrar, ajustar líneas y cambiar el tema o tamaño. El índice detecta declaraciones sencillas y títulos Markdown. Los avisos de sintaxis son orientativos. Ctrl+S guarda los cambios.

Versiones guarda las diez últimas copias previas a los cambios de cada ruta desde que instalas esta versión. Toca una para ver el inicio del texto y elige Cargar en editor. Para reemplazar el archivo, pulsa Guardar. Las versiones son privadas de la app, pueden incluir información sensible y se pierden al desinstalar. No forman parte del ZIP de proyecto.

## Terminal

- Lupa o Ctrl+Mayús+K para buscar herramientas. El filtro ignora tildes. Ctrl+Mayús+1 a 4 cambia de pestaña.
- Abre Organizar en el menú para nombrar una pestaña, guardar texto seleccionado o activar el modo foco. Repite la acción para recuperar el teclado auxiliar.
- En la vista dividida, ⇄ cambia la vista secundaria con tres o cuatro pestañas. Toca el título para controlar esa terminal.
- En Recetas filtra entre 18 comandos. Toca Guardar para añadir uno a Mis comandos o toca la receta para insertarla. Revisa la línea antes de pulsar Intro. No guardes contraseñas ni claves como comandos.
- En Mis comandos usa Editar para corregir, borrar o colocar el comando arriba.

Se mantiene la base nativa de 1.26. Esta compilación recompila Java, la interfaz y recursos. Las pruebas de navegador simulan la comunicación con Android. No se ha probado en un teléfono físico.
