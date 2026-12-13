## Novedades de la 1.21

- **Ubuntu** abre una sesión preparada con una sola llamada a PRoot. Las comprobaciones de versión y arquitectura siguen disponibles con `Ubuntu --check`.
- **Menú ⋯**. Historial activa la búsqueda inversa de Bash. Scripts .py prepara una lista de la carpeta actual. Diagnóstico comprueba espacio y dependencias según la consola. Revisa el comando y pulsa Intro para ejecutarlo.
- **Python3** funciona también con mayúscula. Desde Bash, si el nombre del archivo solo difiere en mayúsculas, se sugieren coincidencias sin ejecutar otro archivo.
- **Salida y sesiones**. Bloques de hasta 64 KiB, menos llamadas al cambiar el tamaño y menos actualizaciones repetidas de la notificación.
- **Monitor APT**. Tras cinco comprobaciones tranquilas pasa de 3 a 12 segundos entre consultas. Las operaciones manuales breves pueden terminar entre consultas. Se vuelven a comprobar los bloqueos al cerrar.

Para actualizar desde la 1.20 firmada espera a que termine APT, cierra las sesiones y abre la APK de esta publicación sin desinstalar. Evita las APK de prueba de Actions porque usan otra firma.
