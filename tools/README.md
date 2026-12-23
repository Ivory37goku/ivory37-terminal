# Publicación de Ivory37

Desde la raíz del proyecto, el flujo de descargas ejecuta `python3 -m tools.ivory37_build.estable` y el de instaladores ejecuta `python3 -m tools.ivory37_build.publicar`. El segundo modifica una publicación real de GitHub. Ambos requieren el contexto y los permisos del flujo correspondiente.

Los proyectos consumidores usan un checkout parcial de este directorio, con el SHA completo del commit revisado. Para adoptar una revisión, actualiza el campo `ref` del paso de herramientas en los flujos consumidores. Conserva el commit de referencia accesible. Evita referenciar una rama mutable.

Ejecuta `python3 tests/releases.py` para comprobar los seis tipos de ficha sin acceder a GitHub.
