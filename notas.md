## Novedades de la 1.20

- Desde Bash se aceptan `Ubuntu` y `ubuntu`, incluidas sus opciones. Dentro del entorno virtual funcionan `Python`, `python` y `python3`.
- Al volver a la app se evita reescribir la configuración DNS si sigue igual. Las aperturas consecutivas de Ubuntu y Python reutilizan las direcciones durante un máximo de 60 segundos. `Ubuntu --check` fuerza la actualización.
- La terminal procesa la salida en bloques, agrupa cambios de tamaño por fotograma y evita tareas vacías al terminar de mostrar texto.
- Abrir Ubuntu ya no borra el registro anterior. En Bash usa **Ver registro** para consultar herramientas y diagnósticos. En Ubuntu usa **Registro APT** para ver las últimas líneas de APT o dpkg. Pulsa Intro para ejecutar el comando.
- Si falta acceso a una carpeta personalizada, Bash indica la ruta afectada.

Para actualizar desde la 1.19 de distribución, espera a que termine APT, cierra las sesiones y abre la APK sin desinstalar. La actualización conserva el identificador de aplicación y la firma. Los artefactos de prueba de Actions llevan otra firma.
