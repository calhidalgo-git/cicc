# CICC Platform: API en Spring Boot

Es la API nueva de CICC (fases 1 y 2 de [migracion/PLAN-MIGRACION.md](migracion/PLAN-MIGRACION.md)). El código está en `backend/`. La app Django sigue en `backend/legacy-django/` hasta el corte.

## Requisitos

- JDK 25. No hace falta instalar Maven, porque el proyecto trae `mvnw`.
- PostgreSQL solo en el servidor. En desarrollo y en las pruebas se usa H2, que viene incluido.

## Arrancar en desarrollo

Desde `backend/`, en PowerShell:

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\temurin-25.0.2"   # o el JDK 25 que tengas
.\mvnw.cmd spring-boot:run
```

- Sin perfil se usa `dev`: H2 en `backend/data/` (fuera de git), Flyway crea las tablas y se crea el administrador demo `admin` / `DemoQA!2026`, como hace `seed_demo` en Django.
- API: `http://localhost:8080/api/v1/...`
- Swagger: `http://localhost:8080/swagger-ui/index.html`. Pide un token en `POST /api/v1/tokens` y pégalo en **Authorize**.

## Pruebas

```powershell
.\mvnw.cmd verify
```

Corren sobre H2 en memoria con el mismo esquema de Flyway que en producción. La integración continua las ejecuta en el job `backend-java`.

## Producción

Se arranca con `SPRING_PROFILES_ACTIVE=prod`. Sin estas variables la aplicación no arranca:

| Variable | Uso |
|---|---|
| `PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER`, `PGPASSWORD` | PostgreSQL (los mismos nombres que en Django) |
| `JWT_SECRET` | Clave de firma de los tokens, de al menos 32 caracteres. Rechaza la clave de desarrollo |
| `CICC_CORS_ALLOWED_ORIGINS` | Dirección del frontend Angular, separadas por comas |
| `CICC_ADMIN_USERNAME`, `CICC_ADMIN_PASSWORD` | Opcionales: crean el primer administrador si no existe. Reemplazan a `createsuperuser` |
| `PORT` | Opcional, por defecto 8080 |

El esquema lo crea y actualiza Flyway (`src/main/resources/db/migration`). Hibernate solo lo valida (`ddl-auto=validate`), así que nunca cambia tablas por su cuenta.

## Estructura

DDD por bounded context, con el estilo de learning-center-platform:

```
src/main/java/com/cicc/platform/
  shared/   Result, ApplicationError, errores RFC 9457, i18n, OpenAPI, auditoría JPA
  iam/      usuarios, roles, permisos y JWT
    domain/          agregado User, entidad Role, value objects Roles, Permissions y PasswordPolicy, commands y queries
    application/     command services y query services (CQRS)
    infrastructure/  persistencia JPA, BCrypt, JWT y Spring Security
    interfaces/      controllers REST, resources y assemblers; facade para otros contextos
```

Los mensajes de error salen en inglés o en español según `Accept-Language` (`messages.properties` y `messages_es.properties`).

## iam: roles y permisos

Son los mismos cuatro roles y la misma matriz que `hub/services/roles.py` en Django. Los códigos de permiso también son los mismos (`view_reports`, `change_lesson`, ...). El rol y cada permiso viajan como authorities, así que un endpoint se protege con `@PreAuthorize("hasAuthority('view_reports')")`.

| Rol | Permisos |
|---|---|
| `ROLE_PARTICIPANT` | Ninguno: aprende y rinde evaluaciones |
| `ROLE_EDITOR` | Ver, agregar y cambiar recursos, versiones, rutas y lecciones; ver y cambiar la teoría del menú; ver credenciales |
| `ROLE_EVALUATOR` | Ver, agregar y cambiar preguntas y evaluaciones; auditoría, reportes y credenciales |
| `ROLE_ADMIN` | Todos, incluidos `export_backup` y `manage_users` |

Endpoints:

| Método y ruta | Quién | Respuestas |
|---|---|---|
| `POST /api/v1/tokens` | Público | 200 con token, roles y permisos; 400 si falta un dato; 401 si el usuario no existe, la contraseña es incorrecta o la cuenta está inactiva (siempre el mismo mensaje); 429 si ese usuario está bloqueado desde esa dirección (`details` trae los minutos que faltan) |
| `POST /api/v1/users` | `manage_users` | 201; 400 si falla la política de contraseñas o el rol no existe; 409 si el usuario ya existe |
| `GET /api/v1/users` | `manage_users` | 200 |
| `GET /api/v1/users/{id}` | `manage_users` | 200 o 404 |
| `PUT /api/v1/users/{id}/activation` con `{"active": false}` | `manage_users` | 200; 400 sin `active`; 404; 422 si el administrador intenta desactivarse a sí mismo. Queda en la auditoría «Activa cuenta X» o «Desactiva cuenta X» |
| `GET /api/v1/users/me` | Cualquier usuario autenticado | 200 con roles y permisos; el frontend arma el menú con esto |
| `PUT /api/v1/users/me/password` | Cualquier usuario autenticado | 204; 400 si la contraseña actual está mal o la nueva no cumple la política |
| `GET /api/v1/roles` | `manage_users` | 200 con los cuatro roles y sus permisos |

No hay registro público: las cuentas las crea un administrador (D11). La política de contraseñas es la misma de los validadores de Django: al menos 8 caracteres, no solo dígitos y distinta del usuario.

Las cuentas no se borran: se desactivan, para no perder su avance, sus intentos ni su auditoría. Una cuenta inactiva no inicia sesión, y sus tokens dejan de servir en la siguiente petición porque el filtro JWT revisa la cuenta cada vez.

### Bloqueo de inicio de sesión (reemplazo de D14)

Hace lo mismo que `django-axes` en T08: 5 fallos del mismo usuario desde la misma dirección bloquean esa combinación 15 minutos, aun con la contraseña correcta. Un inicio correcto borra el contador, y un fallo más antiguo que el bloqueo se olvida. Los usuarios que no existen también se bloquean, para que la respuesta no revele cuáles existen.

- Los fallos se guardan en la tabla `login_failures` (V8), así que el bloqueo sobrevive a un reinicio.
- Se ajusta con `cicc.login.max-failures` y `cicc.login.lock-minutes` en `application.properties`.
- Para desbloquear antes de tiempo, un administrador vuelve a activar la cuenta (`PUT /api/v1/users/{id}/activation` con `{"active": true}`): eso borra sus fallos desde cualquier dirección.
- Detrás de un proxy, la dirección del cliente sale de `X-Forwarded-For` solo porque el perfil `prod` tiene `server.forward-headers-strategy=framework`. Si la API se publica sin proxy, hay que quitar ese ajuste, porque si no cualquiera podría inventar su dirección y saltarse el bloqueo.

En la auditoría quedan «Inicio de sesión» (con la persona), «Intento fallido de inicio de sesión: X» e «Inicio de sesión bloqueado: X» (sin persona, con el usuario escrito recortado a 50 caracteres; nunca la contraseña) y «Cambio de contraseña».

## learning: rutas, lecciones y avance

Al arrancar se crean los tres cursos oficiales que falten, con sus lecciones, desde `src/main/resources/content/courses/`. Son los mismos archivos de `hub/content/courses/` en Django. Lo que ya existe no se reescribe, igual que `load_courses` sin `--force`. Una lección oficial cuya posición ocupa una lección propia no se crea, y queda un aviso en el log.

- El slug de un curso oficial no cambia, y ninguna ruta local puede tomarlo (D4). Si una ruta local se llama igual que un curso, recibe `fundamentos-qa-2`.
- El HTML de rutas y lecciones se sanea al guardar con la misma lista blanca que `nh3` (D5): `img` solo hacia `/privado/<sha256>/` y enlaces solo `http`, `https`, `mailto` o relativos. `body` es el texto plano y es lo que usa la búsqueda.
- La posición de una lección es única en su ruta. El avance es uno por persona y lección, y nunca se borra: una lección con avance no se puede eliminar.

| Método y ruta | Quién | Respuestas |
|---|---|---|
| `GET /api/v1/learning-paths` | Cualquier usuario autenticado | 200: catálogo con lecciones, completadas y porcentaje de quien consulta |
| `GET /api/v1/learning-paths/{slug}` | Cualquier usuario autenticado | 200: portada con introducción, lecciones y avance; 404 |
| `GET /api/v1/learning-paths/{slug}/lessons/{position}` | Cualquier usuario autenticado | 200: lección con número, total, anterior, siguiente y si está completada; 404 |
| `POST /api/v1/learning-paths` | `add_learningpath` | 201; 400; 409 si el slug existe; 422 si es de un curso oficial |
| `PUT /api/v1/learning-paths/{id}` | `change_learningpath` | 200; 404; 409; 422 si cambia el slug de un curso oficial |
| `POST /api/v1/learning-paths/{id}/lessons` | `add_lesson` | 201; 404; 409 si la posición está ocupada |
| `GET /api/v1/lessons` | Cualquier usuario autenticado | 200: todas las lecciones, con lo completado por quien consulta |
| `PUT /api/v1/lessons/{id}` | `change_lesson` | 200; 404; 409 |
| `PUT /api/v1/lessons/{id}/learning-path` con `{learningPathId, position}` | `change_lesson` | 200: la lección pasa a otra ruta con su avance; 404 si no existe la lección o la ruta; 409 si la posición está ocupada; 422 si es una lección oficial, que siempre se queda en su curso |
| `POST /api/v1/lessons/{id}/completions` | Cualquier usuario autenticado | 200 (repetirlo no cambia nada); 404 |

Lo que Django hace y aquí no: las redirecciones `/qa/...` (D7) son del frontend. `mark_intact_lessons` no hace falta, porque la migración de datos de la fase 5 trae la marca oficial.

### Temas de la biblioteca: el conocimiento del área como cursos

Rafael decidió el 2-12-2026 que cada tema del conocimiento del área, dentro de Biblioteca, funcione como un curso: agrupa las rutas que le corresponden, con sus lecciones y el avance de cada persona. Una ruta tiene a lo sumo un `topic`, que es la clave de una sección que cuelga de Biblioteca (`knowledge`, `environment`, `mainframe`, `distributed`, `lifecycle`, `tools`, `procedures`, `incidents`, `glossary` o `components`). Sigue apareciendo también en el catálogo de rutas.

| Método y ruta | Quién | Respuestas |
|---|---|---|
| `GET /api/v1/knowledge-topics` | Cualquier usuario autenticado | 200: los 10 temas en el orden del menú, cada uno con sus cursos, lecciones, completadas y porcentaje de quien consulta. Un tema sin cursos solo tiene su teoría |
| `GET /api/v1/learning-paths?topic=mainframe` | Cualquier usuario autenticado | 200: solo las rutas de ese tema |
| `PUT /api/v1/learning-paths/{id}/topic` con `{"topic": "mainframe"}` o `{"topic": null}` | `change_learningpath` | 200; 400 si no es un tema de la biblioteca; 404 |

- Los cursos oficiales traen su tema en `course.json`: Fundamentos QA y QA Avanzado en `lifecycle`, Certificación de un requerimiento en `procedures` (Flyway V10 los asigna también en una base que ya existía).
- Los cursos del área lo traen en el manifiesto (`"topic"` en cada curso). El tema se aplica también a las rutas que ya existen, sin `--update` y sin tocar sus lecciones.
- En la base de desarrollo quedó así: Conocimiento del área, 01 (6 lecciones); Mainframe, 03 a 07 (67); Distribuido, 08, 09 y 11 (48); Ciclo de vida, los dos cursos oficiales de QA (17); Herramientas QA / ClearQuest, 02 (9); Procedimientos, 10 y Certificación de un requerimiento (14). Ambiente, Incidentes, Glosario y Mapa de componentes no tienen cursos todavía.

### Importar la documentación del área (aula virtual)

Reemplaza a `manage.py import_docs`, con el mismo manifiesto y las mismas reglas (ver `IMPORTAR-DOCUMENTACION.md`): cada curso del manifiesto es una ruta, cada `.md` una lección, las claves se cifran y se reemplazan por `⟦secreto:N⟧`, y las imágenes se cifran y quedan como `<img src="/privado/<sha256>/">`. El Markdown se convierte con commonmark (tablas GFM) en lugar de `markdown` de Python. Todo o nada: ante cualquier error no se guarda nada en la base.

Se ejecuta al arrancar la aplicación con estos argumentos:

```powershell
$env:CICC_DATA_KEY = '...'   # la misma de backend/legacy-django/.env
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--cicc.import.manifest=..\..\contenido-bn\manifest.json --cicc.import.exit=true"
```

| Argumento | Uso |
|---|---|
| `--cicc.import.manifest=<ruta>` | Obligatorio. Sin él, la aplicación arranca sin importar nada |
| `--cicc.import.source=<carpeta>` | Reemplaza el `source` del manifiesto. Un `source` relativo se lee desde la carpeta del manifiesto |
| `--cicc.import.update=true` | Reescribe las rutas y lecciones que ya existen, en su lugar, así que el avance se conserva |
| `--cicc.import.exit=true` | Detiene la aplicación al terminar; sale con código 1 si falló |

Con el contenido BN en la base de desarrollo (2-12-2026) se crearon 11 rutas, 138 lecciones, 31 datos protegidos y 796 imágenes cifradas, sin ninguna imagen faltante: los mismos números que la importación de Django.

Una diferencia a propósito: `\|` y `\<` que deja pandoc se le pasan a commonmark, que los muestra como `|` dentro de una tabla y como `<` literal. Django los quitaba antes de convertir, y eso partía la celda o borraba el texto entre `<` y `>`.

## audit: registro de acciones

Otros contextos registran lo que hace cada persona con `AuditContextFacade.record(usuario, acción)`, igual que `log()` en Django: descargas, evaluaciones, exportaciones y consultas de datos protegidos. Los registros no se editan. Si se borra la cuenta, el registro queda sin usuario.

| Método y ruta | Quién | Respuestas |
|---|---|---|
| `GET /api/v1/audit-records?limit=100` | `view_audit` | 200, de lo más reciente a lo más antiguo (de 1 a 500; por defecto 100, como la página de Django); 400 si el límite está fuera de rango |

## library: biblioteca, versiones y descargas

- Áreas: `Mainframe`, `Distribuido` y `Transversal`. Tipos: `Documento` (por defecto), `Video`, `Enlace` o la clave de un módulo del menú (`knowledge`, `glossary`...), que se muestra con su nombre (`displayKind`).
- Un recurso con `learningPathId` muestra el nombre de esa ruta (`displayTitle`) y trae `learningPathSlug` para que el frontend abra la ruta (decisión de Carlos del 21-11-2026).
- Los participantes solo ven los recursos publicados. Quien tiene `change_resource` también ve los no publicados (en la lista, con `all=true`).
- Los archivos se guardan en `CICC_STORAGE_DIR` (por defecto `backend/private_storage/`, fuera de git) con un nombre limpio y único. Ninguna ruta puede salir de esa carpeta. Tamaño máximo: 50 MB.

| Método y ruta | Quién | Respuestas |
|---|---|---|
| `GET /api/v1/resources?q=&area=&kind=&all=` | Cualquier usuario autenticado | 200. `q` busca en título, descripción y área sin distinguir mayúsculas. Videoteca es `kind=Video`; Enlaces, `kind=Enlace` |
| `GET /api/v1/resources/{id}` | Cualquier usuario autenticado | 200 con sus versiones; 404 si no existe o no está publicado |
| `POST /api/v1/resources` | `add_resource` | 201; 400 (área desconocida, url que no es http o https); 404 si la ruta no existe |
| `PUT /api/v1/resources/{id}` | `change_resource` | 200; 400; 404 |
| `POST /api/v1/resources/{id}/versions` (multipart: `notes`, `number` opcional, `file` opcional) | `add_resourceversion` | 201 (sin número, toma el siguiente); 404; 409 si el número existe |
| `GET /api/v1/resource-versions/{id}/file` | Cualquier usuario autenticado | 200 como adjunto, y queda en la auditoría «Descarga recurso N versión M»; 404 si no hay archivo o el recurso no está publicado |

El vínculo automático de los recursos históricos con su curso (`link_legacy_resources`) no se portó: la migración de datos de la fase 5 trae `learning_path_id` ya puesto.

## content: menú y teoría de cada sección

- El menú son las mismas 26 secciones de `NAV` en Django. Cada una trae `group` (`start`, `learn`, `evaluate` o `manage`) y `parent`. «Conocimiento del área», sus ocho temas y «Mapa de componentes» cuelgan de «Biblioteca» (`parent: "library"`) y van justo después de ella, como pidió Rafael el 2-12-2026. El frontend los dibuja debajo de Biblioteca y los pliega. Las secciones con permiso (`GATES`) son: `questions` (`change_question`), `reports` (`view_reports`), `users`, `roles` y `settings` (`manage_users`, que reemplaza a `auth.view_user`, `auth.view_group` y `auth.change_group`), `audit` (`view_audit`) y `backups` (`export_backup`). Un participante ve 19.
- Al arrancar se crea una página de teoría vacía por cada sección que no la tenga (`ensure_pages`). El Editor la escribe con `change_sectionpage`: título, introducción y bloques, todo en HTML saneado. Guardar reemplaza los bloques y deja el origen en `ADMIN`.

| Método y ruta | Quién | Respuestas |
|---|---|---|
| `GET /api/v1/navigation` | Cualquier usuario autenticado | 200: las secciones que puede abrir, con nombre e icono |
| `GET /api/v1/section-pages/{slug}` | Quien puede abrir esa sección | 200 con `empty` si no hay teoría; 403 si su rol no la abre; 404 si no es una sección del menú |
| `PUT /api/v1/section-pages/{slug}` | `change_sectionpage` | 200; 400 si falta el título o un bloque no tiene título; 404 |

La teoría también se carga desde archivos, como `load_pages`: al arrancar se leen `src/main/resources/content/pages/<sección>.md` o `.html`, con el formato de `memoria/contenido/README.md`. Una página editada por el Editor no se toca, salvo con `--cicc.pages.force=true`, y un archivo que no cambió no se vuelve a escribir (Flyway V9 agrega `source_hash`). Hoy esa carpeta no tiene archivos, igual que en Django.

## assessment: evaluaciones, banco de preguntas, intentos y Excel

Aquí se implementa lo que pedía la tarea T07 y Django todavía no tenía:

- **Copia de preguntas (D8).** Al iniciar, el intento guarda una copia de sus preguntas (`snapshot`). El examen, la validación de respuestas, la nota y los resultados leen solo de esa copia. Editar el banco no cambia ningún intento, abierto o cerrado.
- **Un intento abierto (D9).** Si ya hay uno abierto, iniciar devuelve ese mismo intento (200 en lugar de 201). Lo garantiza la base con `UNIQUE(user_id, open_assessment_id)`; esa columna vuelve a `NULL` al cerrar el intento. Funciona en PostgreSQL y en H2.
- **Límite de intentos.** `maxAttempts` (0 = sin límite) cuenta los intentos cerrados. Sin intentos disponibles, iniciar responde 403, y el catálogo muestra `attemptsUsed`, `attemptsLeft` y `canStart`.
- **Vencidos.** Cada 5 minutos una tarea programada cierra y califica los intentos vencidos (`cicc.attempts.close-expired-every`). Consultar un intento vencido también lo cierra.
- **Examen sin respuestas.** Mientras el intento está abierto, la respuesta no trae la opción correcta ni la explicación.
- **Nota:** porcentaje de aciertos con un decimal, como `round(…, 1)` en Django. Las preguntas sin responder cuentan como error.
- **Excel.** Mismos límites y formato que Django (2 MB, 500 preguntas, encabezados exactos, todo o nada), más los de T07: más de 20 MB descomprimidos o más de 200 partes se rechaza, y en el reporte el texto que empieza con `=`, `+`, `-`, `@`, tabulador o retorno lleva un apóstrofo delante.

| Método y ruta | Quién | Respuestas |
|---|---|---|
| `GET /api/v1/assessments` | Cualquier usuario autenticado | 200: catálogo con preguntas, intentos usados y disponibles, intento abierto y si aprobó |
| `GET /api/v1/assessments/{id}` | Cualquier usuario autenticado | 200; 404 |
| `POST /api/v1/assessments` | `add_assessment` | 201 (20 minutos y 70 % si no se indican); 400 (minutos fuera de 1 a 240, nota fuera de 0 a 100) |
| `PUT /api/v1/assessments/{id}` | `change_assessment` | 200; 400; 404 |
| `GET /api/v1/assessments/{id}/questions` | `view_question` | 200 con la opción correcta y la explicación |
| `POST /api/v1/assessments/{id}/questions` | `add_question` | 201; 400 (menos de dos opciones o índice fuera de rango); 404 |
| `GET /api/v1/questions` | `view_question` | 200: el banco completo |
| `PUT /api/v1/questions/{id}` | `change_question` | 200; 400; 404 |
| `POST /api/v1/assessments/{id}/attempts` | Cualquier usuario autenticado | 201 nuevo o 200 el abierto; 400 sin preguntas; 403 sin intentos; 404. En la auditoría: «Inicio evaluación N» |
| `GET /api/v1/attempts` | Cualquier usuario autenticado | 200: mis intentos cerrados (Mis resultados) |
| `GET /api/v1/attempts/{id}` | Dueño del intento | 200: abierto, con las preguntas y la fecha límite; cerrado, con nota y resultados. 404 si es de otra persona |
| `PUT /api/v1/attempts/{id}/answers` | Dueño del intento | 200 `{saved, at}`. 400 si una respuesta no corresponde (solo números enteros). 409 con `details: closed` o `details: expired`; un intento vencido se califica en ese momento |
| `POST /api/v1/attempts/{id}/submissions` | Dueño del intento | 200 con nota y resultados; repetirlo no cambia nada. En la auditoría: «Finaliza evaluación N: X%» |
| `GET /api/v1/question-imports/template` | `add_question` | La plantilla `.xlsx` |
| `POST /api/v1/question-imports` (multipart `file`) | `add_question` | 201 `{imported}`; 400 sin importar nada. En la auditoría: «Importación Excel: N preguntas» |
| `GET /api/v1/reports/attempts` | `view_reports` | `.xlsx` con usuario, evaluación, área, puntaje y estado. En la auditoría: «Exportación reporte Excel» |

Las respuestas mal formadas (JSON inválido, falta el archivo, un id que no es número) ahora responden 400 en toda la API; antes caían en el manejador genérico como 500.

## vault: datos protegidos del contenido importado

Las claves y las imágenes que `import_docs` sacó de la documentación del área se guardan cifradas con `CICC_DATA_KEY`. Se usa la misma clave y el mismo formato que en Django (Fernet), así que al migrar la base lo cifrado se sigue leyendo. Sin la clave no se puede leer nada: respáldala aparte de la base de datos.

- El texto de una lección guarda la marca `⟦secreto:N⟧`. Quien tiene `view_secret` (Editor, Evaluador y Administrador) pide el valor, y cada consulta queda en la auditoría. La respuesta lleva `Cache-Control: no-store`.
- Las imágenes cifradas se guardan una sola vez (la clave es el SHA-256 del contenido) y se sirven descifradas a cualquier usuario autenticado. El HTML apunta a `/privado/<clave>/`. Como el navegador no manda el token en un `<img>`, el frontend las descarga con `HttpClient` y las muestra como `blob:`.

| Método y ruta | Quién | Respuestas |
|---|---|---|
| `POST /api/v1/secrets/{id}/revelations` | `view_secret` | 200 `{value}`; 403; 404; 500 si falta la clave o no es la que cifró el dato |
| `GET /api/v1/private-assets/{sha256}` | Cualquier usuario autenticado | 200 con el contenido descifrado; 404 |

La documentación del área se importa con la API (ver «Importar la documentación del área» en learning).

Para una instalación nueva, `--cicc.generate-data-key=true` imprime una `CICC_DATA_KEY` nueva y cierra la aplicación, como `generate_data_key --print`. Nunca cambia la clave en uso: si ya hay una, avisa que no se reemplace. Si el servidor ya tiene datos de Django, usa la misma clave de su `.env`.

## overview: búsqueda global, dashboard y respaldo

Lecturas que combinan varios contextos a través de sus facades. Este paquete no tiene dominio propio.

| Método y ruta | Quién | Respuestas |
|---|---|---|
| `GET /api/v1/search?q=` | Cualquier usuario autenticado | 200 con recursos publicados, lecciones, rutas, teoría de las secciones que la persona puede abrir y evaluaciones. Sin texto, todo vacío |
| `GET /api/v1/dashboard` | Cualquier usuario autenticado | 200: total de recursos, lecciones completadas, evaluaciones, lecciones, áreas con recursos publicados, próxima evaluación sugerida (la primera no aprobada) y rutas |
| `POST /api/v1/backups` | `export_backup` | 200 con `cicc-content-backup.json`, que queda en la auditoría |
| `POST /api/v1/backups/restorations` (multipart `file`) | `export_backup` | 200 con las filas restauradas por tabla; 400 si no es un respaldo de CICC o nombra personas sin cuenta; 409 si la base ya tiene avance o intentos. Queda en la auditoría «Restauración respaldo de contenido: N filas» |

El respaldo trae las mismas 11 tablas que `backup_json()` en Django y en el mismo orden: recursos, versiones, rutas, lecciones, páginas, bloques, evaluaciones, preguntas, avance, intentos y auditoría. Las personas van por nombre de usuario, no por id. No incluye contraseñas, datos protegidos ni adjuntos. En el servidor, el respaldo completo sigue siendo el de PostgreSQL (T10).

Restaurar el JSON:

- Solo en una base sin avance ni intentos, o sea, una instalación nueva. Así nunca se pisan los datos de las personas.
- El contenido (recursos, versiones, rutas, lecciones, teoría, evaluaciones y preguntas) se reemplaza por el del respaldo con los mismos ids, incluidos los cursos oficiales y las páginas vacías que se crean al arrancar.
- Las personas van por nombre de usuario. Quien tenga avance o intentos en el respaldo debe tener cuenta antes de restaurar; si falta alguna, no se restaura nada y el error dice cuáles faltan. En la auditoría y en la teoría, una persona que no existe queda vacía.
- La auditoría del respaldo se agrega a la que ya hay, con ids nuevos. Los contadores de id siguen después de lo restaurado.
- Los adjuntos de las versiones no vienen en el respaldo: copia `private_storage/` aparte. Tampoco vienen los datos protegidos (`secrets`, `private_assets`), así que las marcas `⟦secreto:N⟧` y las imágenes de las lecciones importadas necesitan la base o la importación de origen.

## Migración de datos desde Django (fase 5)

Detalle y pasos en `migracion/MIGRACION-DE-DATOS.md`. En resumen: `manage.py export_migration <carpeta>` en Django y `--cicc.migrate.bundle=<carpeta>` en la API, sobre una base nueva y con la misma `CICC_DATA_KEY`.

Las contraseñas de Django (`pbkdf2_sha256$…`) sirven en la API, y en el primer inicio de sesión correcto se vuelven a guardar con BCrypt. Esto deja abierta la pregunta 2 del plan: si Carlos prefiere que cada persona restablezca su contraseña, basta con no copiar el hash.

## Integración continua

- `backend-java`: la suite sobre H2.
- `backend-java-postgres`: la misma suite sobre PostgreSQL 16, con `SPRING_DATASOURCE_*` apuntando al servicio del job. `BackupRestoreApiTest` y `DjangoBundleImportTest` reemplazan el contenido, así que usan su propia base: H2 por defecto, o la de `CICC_TEST_RESTORE_DB_URL` y `CICC_TEST_MIGRATION_DB_URL`.

Para correr la suite contra un PostgreSQL local, crea tres bases vacías y define estas variables (la contraseña, solo en la sesión):

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5432/cicc_api_test"
$env:CICC_TEST_RESTORE_DB_URL = "jdbc:postgresql://localhost:5432/cicc_restore_test"
$env:CICC_TEST_MIGRATION_DB_URL = "jdbc:postgresql://localhost:5432/cicc_migration_test"
$env:SPRING_DATASOURCE_USERNAME = "postgres"
$env:SPRING_DATASOURCE_PASSWORD = "..."
.\mvnw.cmd verify
```

El 2-12-2026 pasaron las 149 pruebas sobre PostgreSQL 17.6, con las 9 migraciones de Flyway.

## Pendiente del backend

- Que el job `backend-java-postgres` corra en GitHub (localmente ya pasa sobre PostgreSQL 17.6).
- Las respuestas de Carlos (sección 6 del plan), sobre todo la 2 (contraseñas) y la 3 (Java 25 en el servidor).
- Fase 6: el corte.
