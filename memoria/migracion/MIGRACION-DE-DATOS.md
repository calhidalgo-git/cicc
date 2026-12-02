# Migración de datos de Django a la API (fase 5)

Copia todo lo que hay en la base de Django a la API nueva: personas, contenido, avance, intentos, auditoría, datos protegidos y adjuntos. Se hace una sola vez, en el corte (fase 6), sobre una base de la API recién creada.

## Qué se copia

| Django | API | Notas |
|---|---|---|
| `auth_user` y sus grupos | `users`, `user_roles` | La contraseña va tal como la guarda Django (`pbkdf2_sha256$…`). La API la acepta y en el primer inicio de sesión la vuelve a guardar con BCrypt. Participante, Editor, Evaluador y Administrador pasan a `ROLE_PARTICIPANT`, `ROLE_EDITOR`, `ROLE_EVALUATOR` y `ROLE_ADMIN`. Un superusuario es `ROLE_ADMIN`, y alguien sin grupo es Participante |
| Las 11 tablas del respaldo | Las mismas tablas, con los mismos ids | Con eso se mantienen todas las referencias entre tablas y las marcas de las lecciones |
| `Secret`, `PrivateAsset` | `secrets`, `private_assets` | Lo cifrado se copia tal cual: la API lo lee con la misma `CICC_DATA_KEY` |
| Archivos de `private_storage/` | `cicc.storage.dir` | Adjuntos de las versiones e imágenes cifradas, con la misma ruta relativa |

Cambios de forma que hace el exportador:

- Django no guardaba copia de las preguntas en el intento (D8 es de la API). Cada intento migrado recibe la copia de las preguntas que tiene hoy su evaluación.
- Django permitía varios intentos abiertos de la misma persona en la misma evaluación (D9 es de la API). Queda abierto el más reciente y los anteriores quedan sin abrir. La API los cierra cuando vencen. El exportador avisa de cada uno.
- `max_attempts` es 0 (sin límite), como se comportaba Django.
- Las tablas de Django que no tenían fechas de creación reciben la fecha de la exportación.

## Pasos

1. **Detén la app Django** para que nadie escriba mientras se copia.
2. **Exporta** desde `backend/legacy-django`, a una carpeta nueva **fuera del repositorio**. Tiene datos reales:

   ```powershell
   python manage.py export_migration C:\ruta\fuera\del\repo\cicc-migracion
   ```

   Muestra cuántas filas tiene cada tabla y avisa de cada archivo que no encontró.
3. **Prepara la API** con una base PostgreSQL vacía, `SPRING_PROFILES_ACTIVE=prod`, sus variables (ver `BACKEND.md`) y la **misma** `CICC_DATA_KEY` del `.env` de Django.
4. **Importa**:

   ```powershell
   java -jar platform-1.0.0.jar --cicc.migrate.bundle=C:\ruta\fuera\del\repo\cicc-migracion
   ```

   La aplicación importa, compara los conteos y se detiene. Cada tabla sale como `OK` o `MAL`, con el número de Django y el de la API. Termina con código 0 solo si todo coincide. La auditoría y las cuentas pueden tener más filas en la API (se agrega, y el administrador nuevo puede no estar en Django). El resto debe ser igual.
5. **Arranca la API** normalmente y prueba con una cuenta real: iniciar sesión, ver el avance, abrir una lección con imágenes y revelar una clave.
6. **Borra la carpeta del paquete**.

La importación se niega si la base de la API ya tiene avance o intentos, y no hace nada si falta una cuenta. Todo va en una sola transacción. Las cuentas que ya existen en la API (por ejemplo el administrador creado con `CICC_ADMIN_USERNAME`) se conservan con su contraseña.

## Ensayo del 2-12-2026

Con la base demo de Django (`demo.sqlite3`, con la documentación BN importada) en una base H2 nueva:

| Tabla | Django | API |
|---|---|---|
| users | 4 | 4 |
| resources | 32 | 32 |
| resource_versions | 12 | 12 |
| learning_paths | 17 | 17 |
| lessons | 177 | 177 |
| section_pages | 26 | 26 |
| section_blocks | 0 | 0 |
| assessments | 2 | 2 |
| questions | 6 | 6 |
| progress_records | 0 | 0 |
| attempts | 1 | 1 |
| audit_records | 7 | 7 |
| secrets | 31 | 31 |
| private_assets | 796 | 796 |

Se copiaron 800 archivos. Con la API levantada sobre esa base:
- `diego` entró con su contraseña de Django, y la segunda vez ya estaba guardada en BCrypt;
- la lección «GUIA INICIO DE DIA» mostró sus 107 imágenes, y una se descargó como PNG;
- una clave se descifró con la misma `CICC_DATA_KEY`.

La base demo no tiene avance, así que el avance se probó con las pruebas automáticas (`DjangoBundleImportTest`, `test_migration_export`). Falta el ensayo con una copia de la base PostgreSQL de producción.

El ensayo encontró un error, que ya está corregido: el orden del respaldo (el de Django) pone los recursos antes de las rutas que pueden abrir, así que la restauración fallaba si un recurso abría una ruta. Ahora se inserta en orden de dependencias.
