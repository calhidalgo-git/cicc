# Bitácora de implementación

Cada implementador agrega una entrada al final al terminar o bloquear una tarea. No edites entradas de otros. El arquitecto usa este archivo en la revisión final.

## Formato

```
## TNN — Título de la tarea
- Fecha:
- Modelo / herramienta:
- Rama y pull request:
- Estado: En revisión | Bloqueada

### Qué se hizo
(3 a 8 líneas; archivos principales tocados)

### Desviaciones respecto a la tarea
(ninguna, o qué y por qué)

### Verificación
(salida real y resumida de: check, makemigrations --check, test, ruff; más cualquier comprobación manual de los criterios de aceptación)

### Preguntas para el arquitecto
(ninguna, o lista)

### Observaciones
(problemas vistos fuera del alcance, sin arreglar)
```

---

## T01 — Higiene del repositorio y línea base
- Fecha: 2026-11-21
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T01-higiene-y-linea-base` en el proyecto local `CICC_original`, creada desde `main` (`ea61b75`). Sin publicar y sin remoto configurado.
- Estado: En revisión

### Punto de partida
`CICC_original` es un proyecto nuevo, creado el 21-11-2026 a pedido de Carlos. Parte de su versión: el commit `bc7110f` (18-10-2026) más sus cambios locales y el curso de Certificación (commit `ea61b75`). El rediseño `mejoras-cicc` de GitHub no forma parte de este proyecto. Carlos no reconoce la cuenta que lo hizo. Las ramas que se hicieron antes sobre ese rediseño siguen en el repositorio `CICC` como referencia.

### Qué se hizo
| Commit | Contenido |
|---|---|
| `35a9894` | `AGENTS.md`, `CLAUDE.md` y `docs/arquitecto/`, sin cambios respecto al original (commit `a799773` del repositorio CICC). |
| `eb8ea12` | Higiene. Los 18 `.pyc` versionados salen del índice con `git rm --cached` y siguen en disco. `.gitignore` agrega `staticfiles/`, `logs/`, `*.log`, `.ruff_cache/`, `.vercel/`, `.env.*`, `!.env.example` y `demo-credentials.txt`. `pyproject.toml` configura ruff (línea de 100, `py312`, reglas `E F I B UP`, sin `hub/migrations` ni `.venv`). `requirements-dev.txt` agrega `ruff>=0.6,<1`. |
| `9fed336` | Solo formato. `ruff format` en `config/`, `hub/` y `manage.py`. Los tres `import *` pasan a importaciones explícitas. Correcciones de `ruff check` sin cambiar lógica: orden de importaciones, `from django.db.models import Q` al inicio de `views.py`, `type(x) is not int` en lugar de `!=` (equivalentes para tipos), `_label` en un bucle de `seed_demo` y un mensaje partido en dos literales. |

### Desviaciones respecto a la tarea
- **`demo.sqlite3` sigue versionada.** Es la misma excepción que Carlos aprobó el 18-11-2026: el bloque de Vercel de `config/settings.py` la copia del repositorio, y se retira en T02, junto con Vercel.
- **Comillas simples** (`quote-style = "single"`). El código ya las usa, y así el formato no reescribe cada cadena.
- **E501 se ignora solo en `hub/catalog.py` y `seed_demo.py`.** Son textos de contenido de cientos de caracteres; partirlos cambiaría muchas líneas sin aportar legibilidad. En `views.py` la única línea larga se partió.
- **Prueba sin cambios:** en `hub/tests.py`, `l = Lesson.objects.first()` lleva `# noqa: E741` en lugar de renombrar la variable. `ruff --fix` quitó una importación sin uso (`User`) de ese archivo. Es una línea de importación, la excepción que admite la ficha. `ruff format` también reformateó las pruebas, sin cambiar su contenido.

### Verificación
**Paso 1, informe de estado** (antes de los commits de T01):
- `git status`: limpio.
- `git branch -a`: `main` y `tarea/T01-higiene-y-linea-base`. No hay remoto: el proyecto se creó sin conexión a GitHub, así que `origin/mejoras-cicc` no existe aquí y las comparaciones con esa rama no aplican.
- `git log --oneline -10`: `35a9894`, `ea61b75`, `bc7110f Enhance settings.py for Vercel deployment`, `04f08f6`, `88af6a4`, `fdc5fa1`, `2cb0e13`, `41aafd6 Initial commit`.
- `git ls-files` filtrado: 18 `.pyc` en `config/__pycache__/`, `hub/__pycache__/`, `hub/management/…/__pycache__/` y `hub/migrations/__pycache__/`, más `demo.sqlite3`. Ningún `.log`, `.env`, `private_storage/` ni `.venv/`.

**Paso 2, línea base** (`QA_SQLITE=1`, `DEBUG=1`), antes y después de los commits:
```
System check identified no issues (0 silenced).
No changes detected
Ran 12 tests in 7.278s   (antes)
OK
Ran 12 tests in 7.241s   (después)
OK
```
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `40 files already formatted`.
- Comparación del árbol sintáctico de cada `.py` antes y después del formato:
  - Las únicas diferencias son las importaciones explícitas, la importación sin uso quitada en las pruebas y, en el cuerpo, `seed_demo.handle` (`_label`), `views.save` e `views.import_excel` (`is not` y el mensaje partido).
  - `config/settings.py`, `urls.py`, `wsgi.py`, `hub/models.py`, `admin.py`, `catalog.py`, `test_cicc.py` y `manage.py` tienen el mismo cuerpo.
- `git show --stat 9fed336`: no toca `templates/`, `static/`, migraciones ni documentación.

Criterios de aceptación:
- [~] `git ls-files` sin `.sqlite3`, `.pyc`, `.log`, `.env`, `private_storage/` ni `.venv/`: cumplido salvo `demo.sqlite3` (excepción aprobada, se retira en T02).
- [x] `ruff check .` y `ruff format --check .` sin hallazgos.
- [x] Ningún `import *` en `hub/` ni `config/`.
- [x] Las 12 pruebas pasan; solo cambian su formato, una importación y un `# noqa`.
- [x] El commit de formato no toca plantillas, estáticos, migraciones ni documentación.
- [x] La bitácora incluye el informe del paso 1.

### Preguntas para el arquitecto
- Ninguna nueva. La excepción de `demo.sqlite3` y el traslado de ruff a `pyproject.toml` ya los aprobó Carlos.

### Observaciones
- Los `.pyc` siguen en disco y quedan ignorados. Vercel no los necesita.
- El proyecto usa el entorno virtual de la carpeta `CICC` (Django 5.2, ruff 0.17.5), porque esta carpeta aún no tiene uno propio.

## T02 — Configuración por entorno
- Fecha: 2026-11-21
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T02-configuracion-por-entorno` en `CICC_original`, creada desde `tarea/T01-higiene-y-linea-base`. Commit `b9fe456`. Sin publicar.
- Estado: En revisión

### Qué se hizo
Se reutilizó el diseño de la T02 que ya revisó Codex en el repositorio CICC, con sus correcciones, adaptado al código de Carlos:
- **`config/env.py`:** `load_env_file`, `env_bool`, `env_list` y `env_required`.
- **`config/settings.py`:**
  - Sin variables arranca en producción y exige `DJANGO_SECRET_KEY`, `CICC_ALLOWED_HOSTS` y `PGDATABASE`, `PGUSER`, `PGPASSWORD` y `PGHOST`. `PGPORT` vale 5432 por defecto.
  - Rechaza las claves publicadas: la de demo, la que tenía esta configuración antes (`local-prototype-only-change-before-deployment`) y la de ejemplo (`genera-una-clave-aleatoria`).
  - Valida los hosts después de separar la lista.
  - `DEBUG` solo se activa con `DEBUG=1`.
  - `CICC_DEMO=1` usa SQLite y la clave de desarrollo. `QA_SQLITE=1` solo cambia el motor.
  - Incluye `CICC_CSRF_TRUSTED_ORIGINS`, `CICC_HTTPS` (cookies seguras, redirección, HSTS y cabecera del proxy) y los cuatro validadores de contraseña, con un mínimo de 10 caracteres.
  - Se elimina el bloque de Vercel y `.vercel.app`.
- **Archivo `.env`:** se lee de la raíz, si existe, sin sobrescribir variables del sistema. `CICC_ENV_FILE` indica otra ruta o, vacía, ninguna; así las pruebas no dependen del `.env` del desarrollador. `.env.example` deja la clave vacía.
- **Plantillas:** `hub.context_processors.cicc` entrega `cicc_demo`. En `templates/base.html` solo cambian las condiciones de «ENTORNO DEMO» y «Datos ficticios de demostración».
- **Documentación y demo:** `START-DEMO.ps1` usa `CICC_DEMO=1`. El README separa la demo de la instalación con PostgreSQL (`migrate` y `createsuperuser`, sin `seed_demo` y con una clave aleatoria) y documenta las variables. `INSTRUCCIONES-WINDOWS.md` usa `CICC_DEMO`.
- **`demo.sqlite3`:** sale del índice (`git rm --cached`) y sigue en disco con el mismo hash (`09f477c4b8bb…`). Cierra la excepción de T01.
- **Pruebas:** `hub/test_config.py`, con 34. No había `vercel.json` ni carpeta `api/`.

### Desviaciones respecto a la tarea
- **Correcciones de la revisión de Codex incluidas desde el principio.** Son el rechazo de claves conocidas, la validación de hosts después de separar la lista, el aislamiento del `.env` en las pruebas, `QA_SQLITE` sin relajar las `PG*` y los arranques separados en el README.
- **Sin correo ni WhiteNoise.** La versión de Carlos no los tiene, y WhiteNoise corresponde a T09.

### Verificación
- `CICC_DEMO=1`: `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 46 tests in 16.031s` · `OK`. Son las 12 originales más 34 de configuración.
- PostgreSQL 16 local (modo producción, base de pruebas temporal): `check` y `makemigrations --check` sin incidencias. `Ran 46 tests` con `FAILED (failures=1)`: falla `test_excel_and_backup`. **La falla es previa a T02:**
  - La plantilla de importación (`views.py`) trae fija la evaluación con ID 1.
  - En PostgreSQL las secuencias no se reinician entre pruebas, así que la evaluación ya no tiene ID 1.
  - La prueba pasa sola (`Ran 1 test … OK`) y falla dentro de la suite.
  - No se corrigió, porque está fuera del alcance (ver Observaciones).
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `43 files already formatted`.
- Sin variables (`env -i`, `CICC_ENV_FILE` vacía): `manage.py check` termina con `ImproperlyConfigured: Falta la variable de entorno obligatoria DJANGO_SECRET_KEY…`.
- `grep -ril vercel .` (sin `.git`, `.venv`, `docs`): solo `.gitignore`, por la regla `.vercel/` que exige T01.
- **Demo desde cero** (copia temporal sin `demo.sqlite3`, `CICC_DEMO=1`): `migrate` y `seed_demo` funcionaron. `/login/` respondió 200, `ana` inició sesión y `/p/dashboard/` respondió 200 con «ENTORNO DEMO».
  - En modo producción (`QA_SQLITE=1` y variables ficticias), el dashboard no muestra «ENTORNO DEMO» ni «Datos ficticios».
  - `START-DEMO.ps1` no se ejecutó completo, porque crea un entorno virtual nuevo e instala dependencias desde Internet. Se probaron sus mismos pasos con el entorno existente.
- `.env` está ignorado (`.gitignore:6`) y `.env.example` está versionado.

Criterios de aceptación:
- [x] Sin variables, `check` falla nombrando la variable.
- [x] `CICC_DEMO=1` y `test hub` pasan completos.
- [x] `grep -ri vercel` solo encuentra `.gitignore`, que lo exige T01.
- [x] Sin `CICC_DEMO` no aparecen «ENTORNO DEMO» ni «Datos ficticios».
- [~] `START-DEMO.ps1` desde cero: se probaron sus pasos; la instalación desde Internet no se ejecutó.
- [x] `.env` ignorado y `.env.example` versionado.

### Preguntas para el arquitecto
- Ninguna.

### Observaciones
- **ID fijo en la plantilla de importación.** La plantilla trae fija la evaluación con ID 1, y la prueba de Excel falla en PostgreSQL dentro de la suite. Bloqueará el trabajo de PostgreSQL de T03 si no se corrige. Lo natural es corregirlo en T03 (CI) o en T07 (Excel), con la aprobación de Carlos.
- `seed_demo` usa la contraseña fija `DemoQA!2026`, y `START-DEMO.ps1` y el README la muestran. Es alcance de T06.
- `ARQUITECTURA.md` y `CAMBIOS-CICC.md` mencionan `QA_SQLITE` y `DEBUG=0` como antes (T11).

## T03 — Integración continua
- Fecha: 2026-11-21
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T03-integracion-continua` en `CICC_original`, creada desde `tarea/T02-configuracion-por-entorno`. Commits `91e1462` y `f9f9d55`. Sin publicar (el proyecto no tiene remoto).
- Estado: En revisión

### Qué se hizo
- **`.github/workflows/ci.yml`** (`f9f9d55`): se ejecuta en `push` a `main` y en todo `pull_request`, con Python 3.12 y caché de pip. Es idéntico byte a byte al flujo de la T03 anterior del repositorio CICC.
  - `estilo`: `ruff check .` y `ruff format --check .`.
  - `pruebas-sqlite`: `CICC_DEMO=1` y los tres comandos de Django.
  - `pruebas-postgres`: servicio `postgres:16` con comprobación de salud, en modo producción (sin `CICC_DEMO`). Las `PG*`, `DJANGO_SECRET_KEY` y `CICC_ALLOWED_HOSTS=localhost,testserver` son ficticias y van escritas en el flujo. `POSTGRES_USER` es superusuario del servicio y puede crear la base de pruebas.
  - No usa secretos del repositorio.
- **Insignia** del flujo al inicio de `README.md`.
- **Paso 5, prueba que falla solo en PostgreSQL** (`91e1462`): `test_excel_and_backup` fallaba porque `excel_template()` escribía la evaluación con ID 1. El defecto estaba en el código: un usuario real tampoco podía importar la plantilla tal como se descarga si su primera evaluación no era la 1. Carlos autorizó corregirlo en esta tarea (21-11-2026). La fila de ejemplo ahora usa la primera evaluación existente. Hay dos pruebas nuevas en `hub/test_excel_template.py`. La prueba original no cambió.

### Desviaciones respecto a la tarea
- **Defecto corregido en lugar de bloquear la tarea:** el paso 5 pide anotarlo y bloquearla. Se corrigió con la autorización de Carlos.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 48 tests in 17.711s` · `OK`.
- PostgreSQL 16 local en modo producción (equivale al trabajo `pruebas-postgres`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 48 tests in 19.398s` · `OK`. Antes de la corrección: `FAILED (failures=1)`.
- `estilo`: `ruff check .` → `All checks passed!` · `ruff format --check .` → `44 files already formatted`.
- **Control negativo:** se agregó `x=1;y=2` a `hub/context_processors.py`. `ruff format --check .` terminó con código 1 y `ruff check .` con código 1. Después se restauró el archivo.
- YAML: no hay PyYAML en el entorno. El archivo es idéntico (`cmp`) al flujo validado con PyYAML en la T03 anterior.

Criterios de aceptación:
- [ ] Los tres trabajos en verde en el pull request: **pendiente**. El proyecto no está en GitHub; se comprobó en local con los mismos comandos. El 19-11-2026 Carlos aceptó la evidencia local para la T03 anterior; queda a su criterio repetirlo aquí.
- [x] Sin secretos reales ni secretos del repositorio.
- [~] Un error de formato hace fallar `estilo`: comprobado en local.

### Preguntas para el arquitecto
- Ninguna.

### Observaciones
- La insignia apunta a `calhidalgo-git/CICC`. Mientras ese `main` tenga la versión `mejoras-cicc`, mostrará el estado de esa versión y no el de este proyecto.

## T04 — Dividir vistas y plantillas
- Fecha: 2026-11-21
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T04-dividir-vistas-y-plantillas` en `CICC_original`, creada desde `tarea/T03-integracion-continua`. Sin publicar.
- Estado: En revisión

### Qué se hizo
| Commit | Paso | Contenido |
|---|---|---|
| `61c9236` | 1 | Red de seguridad (`test_pages.py`) que pasaba con el código anterior. Cubre las 26 páginas de curso (`/qa/fundamentos` y sus 6 semanas, `/qa/avanzado` y sus 11, `/qa/certificacion` y sus 6 temas) con 200 autenticado, 302 a login y 404 fuera de rango. También un texto distintivo por cada una de las 26 secciones de `NAV` y los códigos 200/403/404/302 por sección para `ana`, `diego`, `lucia`, `admin` y sin sesión. |
| `6d43fd0` | 2–4 | `hub/urls.py` con todas las rutas (mismos patrones y nombres); `config/urls.py` solo con `admin/` e `include('hub.urls')`. `hub/permissions.py` con `NAV`, `GATES`, `allowed()` y `visible_nav(user)`; `hub.views` sigue exportando `NAV`. `hub/views.py` pasa a ser el paquete `hub/views/` con `common`, `pages`, `library`, `learning`, `exams` y `management`, según la sección 5. `hub/services/excel.py` contiene `workbook_response`, la plantilla, la importación y el reporte; es un traslado, sin cambios de lógica. |
| `806ee04` | 5 | Despachador: `page()` valida la sección (404) y el permiso (403) como antes y llama a una función por sección, que devuelve plantilla y contexto y consulta solo lo que usa. |
| `830f8fc` | 6 | Una plantilla por sección en `templates/pages/`, con sangría. El diseño común va en `pages/_section.html`, con bloques y sin condiciones por sección. Biblioteca, videoteca, enlaces, módulos y búsqueda comparten `pages/resources.html`. Se elimina `templates/page.html`. |
| `c4d25d1` | 6 | Valores fijos reemplazados por datos reales (ver abajo). Pruebas en `test_dashboard.py`. |
| `a368ee4` | 7 | Paquete `hub/tests/` con `test_core.py` (antes `hub/tests.py`), `test_cicc.py`, `test_config.py` y `test_pages.py`, más `test_excel_template.py` (T03) y `test_dashboard.py`. Solo cambian las importaciones. |
| `5f48d47` | 8 | Límite de consultas (`test_queries.py`) y optimizaciones sin cambiar lo que se muestra. |

Valores fijos del paso 6:
- `base.html`:
  - La insignia «02» de Evaluaciones muestra el número real. Viene del procesador de contexto y se calcula solo si la plantilla lo usa; el dashboard reutiliza su propio conteo.
  - El rol por defecto pasa de `'Administrador'` a `'Sin rol'`.
- Dashboard:
  - «12 lecciones» → total real (16 en la demo).
  - «Áreas de especialización 02» → número de áreas con recursos publicados, sin contar Transversal.
  - «Tu próximo desafío» → la primera evaluación que la persona no aprobó, o la primera. Muestra su título, minutos y número de preguntas; si no hay evaluaciones, un estado vacío.
- No se tocaron las comparaciones de títulos de recursos del dashboard ni de `resource()`; son de T05 y quedan marcadas con un comentario.

Optimizaciones del paso 8 (consultas máximas por sección, medidas con intentos y avance en la base):

| Sección | Antes | Después |
|---|---|---|
| Biblioteca y búsqueda (`ana`) | 39 (una por tarjeta, por `r.versions.count`) | 7; 10 con texto buscado |
| Glosario | 23 | 7 |
| Roles (`admin`) | 85 | 7 |
| Dashboard (`ana`) | 14 | 11 |
| Rutas | 10 | 8 |
| Máximo general | 85 | **11** (`ana` y `lucia`), 9 (`admin`) |

### Desviaciones respecto a la tarea
- **Áreas de especialización sin Transversal.** La ficha dice «áreas distintas con recursos publicados». El dato se presenta como especialización y viene con el texto «Mainframe + Distribuido», así que no se cuenta Transversal.
- **Descripción del próximo desafío.** El texto fijo («procesos batch, JCL y validación de datos») era de una evaluación concreta. Ahora es una frase general con el área de la evaluación recomendada.
- **El dashboard del participante cuenta preguntas.** El paso 6 exige mostrar el número real de preguntas, así que se usa `COUNT` dentro de la consulta de evaluaciones; nunca se leen las filas. Con usuarios y grupos pasa algo parecido: el menú lateral consulta los grupos y permisos del usuario de la sesión, nunca listados. `test_participant_dashboard_reads_only_its_own_data` lo comprueba.
- **Fragmentos en `templates/partials/`.** No se extrajo ninguno: tras la división no quedan fragmentos repetidos. El diseño común es `pages/_section.html`.
- **La tabla de Usuarios mantiene `'Administrador'`** como rol por defecto, porque la ficha solo nombra `base.html`.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 61 tests in 34.528s` · `OK`.
- PostgreSQL 16 local (modo producción, base de pruebas temporal): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 61 tests in 36.548s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `58 files already formatted`.
- **Mismo HTML.** Antes de empezar se guardó el HTML de 67 direcciones para `ana`, `lucia` y `admin` (201 páginas: las 26 secciones, búsquedas, los 32 recursos, páginas de curso y resultados), con intentos y avance en la base. Se normalizaron los espacios, el token CSRF y las fechas.
  - Después de los pasos 2–4, 5 y 6 (división), las 201 páginas son idénticas.
  - Después del cambio de valores fijos solo cambian los 3 dashboards, con lo previsto: «16 lecciones», el título real de la evaluación y la frase general.
  - Después del paso 8 son idénticas al paso anterior.
- **Revisión visual manual a 1440 y 390 px: pendiente de Carlos.** No se tocaron CSS ni JavaScript, y el HTML es el mismo salvo esos valores del dashboard.

Criterios de aceptación:
- [x] `hub/views.py` y `templates/page.html` ya no existen.
- [x] Las pruebas anteriores pasan sin modificar sus aserciones; solo cambian sus importaciones.
- [x] Ninguna sección supera 12 consultas (máximo 11). El dashboard del participante no lista usuarios ni grupos, no consulta la auditoría y solo cuenta preguntas.
- [x] Las mismas URLs responden los mismos códigos para `ana`, `diego`, `lucia` y `admin` (red de seguridad escrita antes de los cambios).
- [x] No queda ninguno de los valores fijos del paso 6.
- [x] Revisión visual manual: Carlos la hizo el 21-11-2026 y dio su visto bueno.

### Preguntas para el arquitecto
- Ninguna. Las desviaciones están anotadas arriba.

### Observaciones
- Las vistas fuera de `/p/` (examen, resultados, recurso) no se midieron; el paso 8 solo cubre las secciones.
- La tabla de Usuarios sigue mostrando «Administrador» para quien no tiene grupo.

### Revisión de Carlos
- 21-11-2026: Carlos revisó la versión de T04 en la demo y la dio por buena («todo ok»).

## T05 — Cursos al modelo de datos
- Fecha: 2026-11-21
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T05-cursos-al-modelo` en `CICC_original`, creada desde `tarea/T04-dividir-vistas-y-plantillas`. Commits `8fb453b`, `f61b92e` y `9f11fff`. Sin publicar.
- Estado: En revisión

### Punto de partida
- La versión de Carlos coincide con el contexto de la ficha: 23 plantillas de curso, tres portadas, `QA_WEEKS`, `QA_ADVANCED_WEEKS` y `hub/certification.py`. `resource()` y el dashboard decidían por el título del recurso. No hay tablas anteriores de cursos (`CourseWeek` o `WeekProgress`), así que no hay ediciones ni avance que trasladar.
- **Inventario del paso 2:** el HTML de las 23 lecciones y de las tres introducciones usa solo `h2`, `p`, `ul`, `li`, `strong` y `ol`, con `class` en dos `p` y un `h2`. Todo está en la lista de la ficha.
  - Las portadas tienen además `h1`, `article` y `small`. Se quedan en las plantillas Django que enmarcan la página: es el criterio que dio el arquitecto en la ronda anterior.

### Qué se hizo
| Commit | Contenido |
|---|---|
| `8fb453b` | `hub/content/courses/<slug>/` con `course.json`, `intro.html` y `NN.html` para `fundamentos-qa` (6), `qa-avanzado` (11) y `certificacion-requerimiento` (6). Son copia byte a byte de las plantillas; la introducción es el contenido del `article` de cada portada. Los títulos son los completos de las listas. Se agrega `nh3>=0.3,<0.4` (0.3.8, compatible con Python 3.12). |
| `f61b92e` | `LearningPath.slug` (único), `intro_html` y `position` (orden `position`, `id`); `Lesson.body_html` y restricción única (`path`, `position`). `save()` sanea con `nh3` y la lista de la ficha; `Lesson` deriva `body` del HTML. Las rutas nuevas sin slug lo reciben con sufijo. Migraciones 0004 (campos), 0005 (slugs sin duplicados, con los slugs acordados para los tres cursos, y renumeración de posiciones repetidas) y 0006 (únicos). `hub/services/courses.py` y comando `load_courses` (idempotente, `--force`), invocado desde `seed_demo`. Administrador: lecciones en línea y slug prellenado. |
| `9f11fff` | `/rutas/<slug>/` y `/rutas/<slug>/<position>/` en `hub/views/learning.py`, con plantillas `templates/learning/` que reutilizan las clases de las portadas y semanas. Redirecciones 301 desde las seis rutas `/qa/...`; fuera de rango, 404. `complete` acepta `next` validado con `url_has_allowed_host_and_scheme` y por defecto vuelve a la lección. `resource()` siempre muestra el recurso. El dashboard muestra los títulos reales y el bloque «Cursos» con las rutas por `position`. Búsqueda, Rutas y Lecciones enlazan a `/rutas/…`. Se eliminan `QA_WEEKS`, `QA_ADVANCED_WEEKS`, `hub/certification.py`, las vistas antiguas y las nueve plantillas de la ficha. |

### Desviaciones respecto a la tarea
- **Tres migraciones en lugar de una.** En PostgreSQL no conviene modificar filas y alterar la misma tabla en una transacción. La 0005 solo tiene datos.
- **Reversibilidad.** Se revierten sin error, pero se pierden `slug`, `position`, `intro_html` y `body_html`. Al volver a aplicarlas, los tres cursos recuperan su slug y `load_courses --force` repone el contenido. Las ediciones hechas a mano en el administrador después de T05 no se recuperan.
- **Mis lecciones (`/p/lessons/`).** Ahora se ordena por ruta y posición; antes mezclaba lecciones de todas las rutas. Las lecciones de curso muestran un extracto de 40 palabras y «Abrir la lección». Su formulario envía `next` para volver al mismo punto de la lista.
- **Descripción de las rutas.** Fundamentos usa el subtítulo de su portada. Las otras dos portadas no tenían, así que se usa la primera oración de su introducción, sin cambios.
- **CourseRoutes** (`test_pages.py`) espera 301 y el destino correcto, como pide el paso 10.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 80 tests` · `OK`.
- PostgreSQL 16 local (modo producción, base de pruebas temporal): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 80 tests in 42.156s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → sin hallazgos.
- `grep -rln "Guía de pruebas batch\|Checklist de pruebas\|Introducción a DB2" hub templates`: solo `seed_demo.py`, `tests/test_core.py` y `tests/test_courses.py`.
- No quedan las plantillas de cursos: `templates/` contiene `base`, `components`, `exam`, `learning/`, `login`, `notice`, `pages/`, `resource` y `result`.
- **Copia de `demo.sqlite3` con datos** (directorio temporal):
  - Antes se agregó un avance y una lección con posición repetida: 3 rutas, 17 lecciones y 1 avance.
  - Después de `migrate` (0004–0006) y `load_courses`: 6 rutas (`fundamentos-qa` 1, `qa-avanzado` 2, `certificacion-requerimiento` 3) y 40 lecciones. El avance se conserva. Las posiciones repetidas quedaron 1–4 en el mismo orden.
  - Una segunda carga no creó nada. Revertir a 0003 y volver a migrar terminó sin error.
- `hub/tests/test_migrations.py` repite la migración con títulos de ruta y posiciones repetidas, y pasa en SQLite y PostgreSQL.
- **Comparación visual de una lección de cada curso: pendiente de Carlos.** El texto de cada lección coincide con su archivo original (`test_each_lesson_text_matches_its_original_file`).

### Preguntas para el arquitecto
- Ninguna.

### Observaciones
- El dashboard ordenaba las rutas con una anotación que ignoraba `Meta.ordering`; ahora el orden es explícito (`position`, `id`).
- `ARQUITECTURA.md` todavía describe los cursos como plantillas (T11).

### Decisión de Carlos sobre D4
- 21-11-2026: Carlos vetó la consecuencia visible de D4. Los recursos «Guía de pruebas batch y JCL», «Checklist de pruebas de API REST» e «Introducción a DB2 para QA» deben verse como en su versión: con el nombre del curso y abriendo su teoría.
- Para cumplirlo sin depender del título (D6) se agregó `Resource.learning_path` (migración 0007, reversible), que se edita en el administrador. `seed_demo` lo asigna a esos tres recursos. La ficha `/resource/<pk>/` dibuja la portada de la ruta en la misma dirección (200, como antes) y el dashboard usa `display_title`. Commit `63b4f87`.
- La prueba original `test_all_admin_screens` pasa sin cambios. En `test_courses.py`, `test_course_resources_show_their_own_page` se reemplazó por `test_course_resources_open_their_course` y `test_renaming_a_resource_does_not_change_where_it_opens`.
- Verificación: SQLite y PostgreSQL `Ran 81 tests` · `OK`. `ruff check` y `ruff format --check` sin hallazgos. `makemigrations --check` → `No changes detected`.
- Pregunta para el arquitecto: registrar este veto de Carlos en D4.

## T12 — Una página con teoría para cada opción del menú
- Fecha: 2026-11-22
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T12-paginas-del-menu` en `CICC_original`, creada desde `tarea/T05-cursos-al-modelo` (`beec6b6`), en el worktree `CICC-local\original\T12`. Commits `88048ed`, `3bf28e5`, `e7526ea` y `9bb57b9`. Sin publicar.
- Estado: En revisión

### Punto de partida
- Tarea pedida por Carlos el 22-11-2026, antes que T06 y T07. La carpeta de Carlos (`CICC_original`, rama T05) estaba limpia, sin stash y sin `.env`; `demo.sqlite3` no está versionada. No se cambió de rama ni se tocó nada allí.
- Ya existía el respaldo JSON (`/backup/`), pero no una restauración propia: se restaura con `manage.py loaddata`.

### Qué se hizo
| Commit | Contenido |
|---|---|
| `88048ed` | Ficha `tareas/T12-paginas-del-menu.md` y T12 en `PLAN.md`. |
| `3bf28e5` | `SectionPage` (slug único, título, `intro_html`, `intro` en texto plano, origen, fecha y autor de la última edición) y `SectionBlock` (título, `body_html`, `body`, posición). Migraciones 0008 (tablas) y 0009 (una página vacía por cada una de las 26 entradas de `NAV`; al revertir quita solo las vacías). `hub/services/pages.py` y comando `load_pages` (crea las páginas que falten y carga `hub/content/pages/<slug>.md` o `.html`; `--force`). Administrador con bloques en línea; un receptor `pre_save` vuelve a sanear el HTML de páginas, bloques, rutas y lecciones al restaurar con `loaddata`. `seed_demo` da `view_sectionpage` y `change_sectionpage` al Editor (el Administrador ya tiene todos) y ejecuta `load_pages`. Carpeta `hub/content/pages/` con `README.md` y `_ejemplo.md` ficticio. |
| `e7526ea` | `pages/_section.html` dibuja la teoría arriba del contenido de cada sección, o «Contenido pendiente», con «Editar contenido» para quien tiene el permiso. La Búsqueda global agrega «Teoría de las secciones». El respaldo incluye las dos tablas. Seis reglas CSS nuevas en `hub.css` (versión del enlace actualizada). |
| `9bb57b9` | `hub/tests/test_section_pages.py`: 30 pruebas. |

### Desviaciones respecto a la tarea
- **Cómo se protege una edición manual.** Guardar en el administrador marca la página con origen «administrador»; `load_pages` no la toca sin `--force`. Una página cargada desde archivo se actualiza si el archivo cambió (se compara un hash) y no se vuelve a escribir si no cambió.
- **Un único permiso.** Los bloques en línea usan `hub.change_sectionpage`, no permisos propios. En el administrador las páginas no se crean ni se borran: hay una por opción del menú.
- **Sin restricción única en (página, posición)**, para poder intercambiar posiciones en una sola edición del administrador. El orden es `position`, `id`.
- **Markdown propio y limitado** (párrafos, `###`, listas, negrita, cursiva, código y enlaces), porque la sección 8 no permite dependencias nuevas. El HTML escrito dentro de un `.md` se muestra como texto.
- **El archivo de ejemplo empieza con `_`** y no se carga, para que la demo no muestre texto ficticio como si fuera teoría.
- **Búsqueda:** solo muestra teoría de secciones que la persona puede abrir, y no muestra páginas vacías aunque coincida su título.
- **Restauración:** no había un comando de restauración; el saneado se aplica a cualquier `loaddata`.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 111 tests in 69.941s` · `OK`.
- PostgreSQL 16 local (`Iniciar-PostgreSQL.ps1`, modo producción, base temporal `cicc_t12_tmp` creada y borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Found 111 test(s)` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `67 files already formatted`.
- **Copia de `demo.sqlite3`** en el worktree: antes 6 rutas, 39 lecciones, 4 usuarios y 32 recursos. `migrate` aplicó 0008 y 0009: 26 páginas y los mismos datos. `load_pages` dos veces: `Páginas creadas: 0; cargadas desde archivo: 0`. `migrate hub 0007` revirtió sin error (la tabla desaparece) y volver a migrar dejó 26 páginas. El hash SHA-256 del `demo.sqlite3` original fue el mismo antes y después (`333f4566…53ed09`).
- **Consultas:** el máximo por sección sigue en el límite de T04: 12, en `lucia /p/search/?q=prueba` (+1 por la teoría y +1 por buscarla). `test_queries` pasa sin cambios.
- **HTML renderizado** (cliente de pruebas sobre la copia de la demo): el dashboard con el ejemplo cargado muestra el panel de teoría arriba del bloque principal, y el glosario muestra «Contenido pendiente · Editar contenido ↗» para `diego`. Después se vació otra vez el ejemplo.
- **Revisión visual en el navegador: pendiente de Carlos.** La extensión de Chrome no pudo abrir el servidor local.

### Preguntas para el arquitecto
- Ninguna.

### Observaciones
- La búsqueda con texto quedó justo en el límite de 12 consultas. Una sección nueva que consulte más tendrá que optimizar.
- Las tablas de respaldo guardan `updated_by` como id de usuario, igual que `Audit`, `Progress` y `Attempt`; restaurar en una base sin esos usuarios falla. Es de T10.
- En una base que ya existía, el grupo Editor recibe el permiso nuevo al volver a ejecutar `seed_demo` (solo demo) o, más adelante, `bootstrap_roles` (T06).

## T02 — Correcciones de la revisión de Codex (22-11-2026)
- Fecha: 2026-11-22
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T02-configuracion-por-entorno`, worktree `CICC-local\original\T02`. Commit `53128a5`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
Hallazgos de `revision-codex-original-22nov.md`, según el encargo de Carlos del 22-11-2026:
- **Alta: claves publicadas.** `config/settings.py` rechaza en producción, además de las tres de antes:
  - el ejemplo literal del README de T01 (`README.md:25`), `reemplazar-con-un-secreto-aleatorio`;
  - la clave fija que usaban estas pruebas;
  - la clave fija del flujo de CI de T03.
- **Claves efímeras.** `hub/test_config.py` genera la clave de producción con `secrets.token_urlsafe(50)` en cada ejecución. El flujo de CI se corrige en T03.
- **Pruebas nuevas.**
  - El ejemplo histórico exacto se rechaza con PostgreSQL y con `QA_SQLITE=1`.
  - Las dos claves fijas de pruebas y de CI se rechazan.
  - Una clave publicada con espacios alrededor también se rechaza.
  - La clave de las pruebas no es ninguna de las publicadas.
- **Media: pantalla de acceso.** En `templates/login.html`, el bloque «Demostración: admin / …», las otras cuentas, «Solo datos ficticios» y «Credenciales exclusivas para uso local» solo aparecen con `cicc_demo`. Nuevas pruebas `LoginScreen`: `/login/` sin sesión en producción (200, sin la ayuda), con error de acceso y en modo demo (con la ayuda).
- **T01 aprobada.** Por decisión expresa de Carlos (22-11-2026), T01 queda `Hecha` en `PLAN.md`.

### Desviaciones respecto a la tarea
- Ninguna nueva. La protección de `seed_demo` sigue siendo de T06.

### Verificación
Las cinco pruebas nuevas de claves y acceso fallan con la configuración y la plantilla anteriores (`FAILED (failures=5)`) y pasan con la corrección.
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 53 tests in 22.179s` · `OK`.
- PostgreSQL 16 local (`Iniciar-PostgreSQL.ps1`, modo producción, clave aleatoria, base temporal `cicc_corr_t02` creada y borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 53 tests in 22.476s` · `FAILED (failures=1)`. Falla solo `test_excel_and_backup`: es la falla previa del ID fijo de la plantilla Excel, anotada en la entrada original y corregida en T03.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `43 files already formatted`.

### Preguntas para el arquitecto
- Ninguna.

## T03 — Correcciones de la revisión de Codex (22-11-2026)
- Fecha: 2026-11-22
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T03-integracion-continua`, worktree `CICC-local\original\T03`. Merge de T02 `eccc860` y commit `5a757fa`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Merge de T02** con sus correcciones (claves publicadas y pantalla de acceso). En `BITACORA.md` se conservaron las entradas de ambos lados.
- **Insignia.** Se retiró del `README.md` la insignia que apuntaba a `calhidalgo-git/CICC`. En su lugar, una línea explica que el flujo existe, que el proyecto aún no tiene un remoto aprobado y que la evidencia queda en la bitácora.
- **Clave de CI.** `DJANGO_SECRET_KEY` ya no está escrita en `.github/workflows/ci.yml`. El paso «Clave secreta efímera» del trabajo `pruebas-postgres` la genera con `secrets.token_urlsafe(64)`, la oculta con `::add-mask::` y la exporta por `GITHUB_ENV`. La clave fija anterior queda rechazada en producción desde T02.
- **Plantilla Excel.** Se conserva la corrección de `91e1462`. `test_excel_and_backup` y las dos pruebas de `hub/test_excel_template.py` pasan en PostgreSQL.
- **Pruebas nuevas** en `hub/test_config.py`. El flujo no puede contener `DJANGO_SECRET_KEY:` ni las claves publicadas, y debe generarla. El README no enlaza insignias.

### Verificación
- El YAML se cargó con PyYAML (`uv run -p 3.12 --with pyyaml`, sin red). Tiene los trabajos `estilo`, `pruebas-sqlite` y `pruebas-postgres`. El de PostgreSQL ya no tiene `DJANGO_SECRET_KEY` en `env` y sí el paso nuevo antes de `check`. Las tres líneas del paso se ejecutaron en bash con un `GITHUB_ENV` temporal y dejaron una clave de 86 caracteres.
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 57 tests in 19.858s` · `OK`.
- PostgreSQL 16 local (modo producción, clave aleatoria, base temporal `cicc_corr_t03` creada y borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 57 tests in 20.412s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `44 files already formatted`.
- Sigue pendiente la ejecución en GitHub: el proyecto no tiene remoto. Queda a criterio de Carlos aceptar la evidencia local.

### Preguntas para el arquitecto
- Ninguna.

### Decisión de Carlos
- 22-11-2026: Carlos acepta la evidencia local (las pruebas ejecutadas en su PC) en lugar de los tres trabajos en verde en el pull request de GitHub, porque el proyecto no tiene remoto. Con esto se da por cumplido ese criterio de aceptación.
- 22-11-2026: Carlos aprobó T03, que pasa a `Hecha`.

## T04 — Correcciones de la revisión de Codex (22-11-2026)
- Fecha: 2026-11-22
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T04-dividir-vistas-y-plantillas`, worktree `CICC-local\original\T04`. Merge de T03 `e6920c4` y commit `9a5cb18`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Merge de T03** con las correcciones de T02 y T03. En `BITACORA.md` se conservaron las entradas de ambos lados.
- **Áreas del panel (decisión 2 de Carlos, 22-11-2026).** El contador cuenta las tres áreas con recursos publicados: Mainframe, Distribuido y Transversal. Se retira la desviación «Áreas de especialización sin Transversal» de la entrada original.
  - `hub/views/pages.py` usa una sola consulta agrupada por área. Da el total de recursos y las áreas con publicados, en el orden de las opciones del modelo, así que no suma consultas.
  - La línea bajo el número decía «Mainframe + Distribuido», un texto fijo. Ahora nombra las áreas contadas («Mainframe + Distribuido + Transversal» en la demo), para que no contradiga el número.
  - `hub/tests/test_dashboard.py` espera 3 con la demo, 2 al despublicar Distribuido y 1 al despublicar también Transversal.

### Excepción registrada: conteo de preguntas y datos de la sesión
La ficha prohíbe que el dashboard del participante consulte usuarios, grupos o auditoría y que lea preguntas. Por eso queda escrita esta excepción, que ya existía en la implementación y en `hub/tests/test_queries.py` (`test_participant_dashboard_reads_only_its_own_data`):
- **Preguntas.** Solo se cuentan con `COUNT("hub_question"."id")` dentro de la consulta de evaluaciones, para el número real del próximo desafío que exige el paso 6. Ninguna consulta hace `FROM "hub_question"` ni lee enunciados.
- **Usuario y grupos.** Solo se leen el usuario de la sesión, sus grupos y sus permisos (filtrados por su id), que usan la autenticación y el menú lateral. Nunca se listan otros usuarios ni grupos.
- **Auditoría.** No se consulta.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 70 tests in 33.271s` · `OK`.
- PostgreSQL 16 local (modo producción, clave aleatoria, base temporal `cicc_corr_t04` creada y borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 70 tests in 38.892s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `58 files already formatted`.
- `test_queries` pasa sin cambios: ninguna sección supera 12 consultas y el dashboard del participante cumple la excepción anterior.
- Cambio visible: en el panel, «02» pasa a «03» y la línea bajo el número nombra las tres áreas. Falta que Carlos lo vea.

### Preguntas para el arquitecto
- Ninguna.

## T05 — Correcciones de la revisión de Codex (22-11-2026)
- Fecha: 2026-11-22
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T05-cursos-al-modelo`. El trabajo se hizo en el worktree `CICC-local\original\T05`, con HEAD separado, y la rama se adelantó desde la carpeta de Carlos con `merge --ff-only`. Merge de T04 `0b42cc3` y commit `130b628`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Merge de T04** con las correcciones de T02 a T04.
  - En `hub/views/pages.py` se unieron el contador de 3 áreas y el orden y `select_related` de T05.
  - En `BITACORA.md` se conservaron las entradas de ambos lados y la decisión de Carlos sobre D4 sigue dentro de la entrada de T05.
- **Alta: identidad reservada de los tres cursos.** Los slugs `fundamentos-qa`, `qa-avanzado` y `certificacion-requerimiento`, leídos de `hub/content/courses/*/course.json`, solo los usa `load_courses`.
  - `LearningPath.save()` da a una ruta nueva un slug no reservado: una ruta local «Fundamentos QA» queda en `fundamentos-qa-2`. También rechaza que otra ruta tome un slug reservado.
  - `LearningPath.clean()` muestra el error en el administrador.
  - La migración 0005 ya no asigna el slug oficial solo por el título. Lo hace únicamente si la ruta conserva el título y todas las lecciones del curso, con su posición y su título, que es lo que ocurre al volver a aplicarla tras revertir. Una ruta local con el mismo nombre recibe otro slug.
  - Como no hay cambios de esquema, no hace falta una migración nueva. Las bases ya migradas no cambian.
- **Media: vínculos históricos (veto de Carlos a D4).** Cada `course.json` lista en `legacy_resource_titles` los títulos que abrían ese curso en T04: los tres recursos históricos y las variantes que reconocía `resource()`.
  - `load_courses` vincula esos recursos al crear el curso o con `--force`. Solo toca los recursos sin ruta asignada, así que respeta una ruta elegida en el administrador y nunca vincula con una ruta local.
  - Una carga normal no deshace una desvinculación manual. El comando informa los recursos vinculados.
- **Media: respaldo JSON de T04.** `loaddata` admite directamente el archivo de T04, mediante receptores `pre_save` con `raw`:
  - la ruta sin slug recibe uno no reservado;
  - una lección con la posición repetida pasa al final de su ruta;
  - si una fila del respaldo ocuparía un curso oficial que ya existe, la restauración se detiene sin aplicar nada.
  - Hay que restaurar en una base vacía de contenido y ejecutar después `load_courses`. Está documentado en `README.md`.
- **Media: recuperación tras revertir.** Está documentada en `README.md`: qué se pierde al volver a 0003, cómo `load_courses --force` repone el contenido y los vínculos, y cómo un respaldo JSON hecho antes de revertir conserva las ediciones manuales.
- **Baja: rangos históricos.** `/qa/fundamentos/semana/<n>/`, `/qa/avanzado/semana/<n>/` y `/qa/certificacion/tema/<n>/` responden 404 fuera de 1–6, 1–11 y 1–6, aunque la ruta tenga más lecciones. Las ampliaciones se abren en `/rutas/<slug>/<n>/`.
- **Pruebas.**
  - `hub/tests/test_course_identity.py` tiene 13 pruebas: identidad reservada, administrador, carga normal y `--force` con avance, vínculos, rangos antiguos y respaldo de T04 con varias rutas y avance, incluido el rechazo sin cambios.
  - `hub/tests/test_migrations.py` agrega 3 pruebas de actualización real desde 0003.
  - Con el código anterior, las pruebas nuevas dan `FAILED (failures=4, errors=1)`.

### Desviaciones respecto a la tarea
- **Cambio en una prueba existente.** En `test_existing_paths_lessons_and_progress_survive`, una ruta titulada «QA Avanzado y Especialización» y sin lecciones esperaba el slug `qa-avanzado`. Ahora espera `qa-avanzado-y-especializacion`: es una ruta local y el encargo pide que no tome la identidad del curso oficial. El resto de las aserciones no cambió.
- **Migración 0005 modificada.** Solo cambia su lógica de datos. Las bases que ya la aplicaron no se ven afectadas.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 106 tests in 56.214s` · `OK`.
- PostgreSQL 16 local (modo producción, clave aleatoria, base temporal `cicc_corr_t05` creada y borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 106 tests in 65.266s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `62 files already formatted`.
- **Escenarios con datos reales** (copias en el directorio temporal; el `demo.sqlite3` de Carlos conservó su huella `333f4566e875e09a` antes y después):
  1. **Actualización.** Base histórica de T01 (0003) con el código de T04, más una ruta local «Fundamentos QA», su lección «Mi lección local» completada y otro avance. `migrate` y `load_courses` dieron `Rutas creadas: 3; lecciones creadas: 23; reescritas: 0; recursos vinculados: 3`, con 7 rutas y 40 lecciones. La local quedó en `fundamentos-qa-2` con su lección y su avance, y la oficial en `fundamentos-qa` con 6. Los tres recursos históricos responden 200 y abren su ruta. Con `--force`, la ruta local y los avances no cambiaron.
  2. **Respaldo de T04.** El JSON exportado por `/backup/` con T04 tenía 76 objetos. Se restauró con `loaddata` en una base T05 vacía de contenido, con las 4 cuentas: `Installed 76 object(s)`. Se restauraron todos los objetos por modelo, con los avances idénticos. Después, `load_courses` agregó los tres cursos y vinculó los tres recursos.
  3. **Revertir.** En una copia de la demo de Carlos (0007: 6 rutas, 39 lecciones, 23 lecciones y 3 introducciones con HTML, 3 recursos vinculados) se ejecutó `migrate hub 0003` y luego `migrate`. Los tres cursos recuperaron su slug, sin duplicados, y el HTML y los vínculos quedaron en 0. `load_courses` sin `--force` no los repone. `load_courses --force` repuso 23 y 3 HTML y 3 vínculos.
  4. **Recuperar ediciones.** Con una edición manual y un respaldo JSON de T05 hecho antes de revertir, el ciclo revertir, migrar y `loaddata` (`Installed 98 object(s)`) devolvió la edición, el HTML y los vínculos.

### Preguntas para el arquitecto
- Sigue abierta la de la entrada original: registrar en D4 el veto de Carlos.

### Observaciones
- Una base que ya aplicó el T05 anterior con una ruta local llamada como un curso oficial tiene esa ruta mezclada con el curso. No se puede separar de forma automática. No hay indicios de que ocurra en la demo de Carlos: sus 6 rutas son las 3 de la demo y las 3 oficiales.
- Si se edita el título de una lección oficial y después se revierte a 0003, al volver a migrar esa ruta se trata como local y `load_courses` crea el curso de nuevo. Lo indica el README: conviene hacer un respaldo antes de revertir.

## T12 — Integración de las correcciones de T02 a T05 (22-11-2026)
- Fecha: 2026-11-22
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T12-paginas-del-menu`, worktree `CICC-local\original\T12`. Merge de T05 `758c387`. Sin publicar.
- Estado: En revisión

### Qué se hizo
- **Merge de T05** con las correcciones de T02 a T05, sin reescribir la historia.
- **Conflicto en `hub/models.py`.** `LearningPath.save()` reserva los slugs oficiales (T05) y sanea con `clean_learning_path` (T12). Los receptores de restauración de T05 (`restore_learning_path`, `restore_lesson`) conviven con `sanitize_restored_html` de T12.
- **Conflicto en `BITACORA.md`.** Se conservaron las entradas de ambos lados: la de T12 y, a continuación, las correcciones de T02 a T05.
- **`PLAN.md`** se fusionó sin conflicto: T01 está `Hecha` y T12 sigue antes que T06 y T07 (decisión 3 de Carlos).

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 136 tests in 81.204s` · `OK`.
- PostgreSQL 16 local (modo producción, clave aleatoria, base temporal `cicc_corr_t12` creada y borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 136 tests in 89.829s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `68 files already formatted`.
- **Páginas de T12.** Se usó un worktree temporal con una copia del `demo.sqlite3` de esta carpeta. Su huella `2adcff98932634ed` no cambió.
  - `migrate` no tenía nada que aplicar. `load_courses` y `load_pages` no crearon ni cambiaron nada.
  - Las 26 secciones `/p/` respondieron 200 como `admin`, con 26 páginas de sección. El dashboard muestra «Contenido pendiente» y las tres áreas.
  - Los tres recursos históricos abren su curso.
  - `/qa/fundamentos/semana/6/` responde 301 y `/semana/7/` responde 404.
  - La pantalla de acceso de la demo muestra la ayuda.

### Preguntas para el arquitecto
- Ninguna.

## Decisiones de Carlos — 22-11-2026
- **T02, T03 y T04 aprobadas.** Carlos las aprobó de forma expresa tras la segunda revisión de Codex (`revision-codex-original-2.md`). Pasan a `Hecha` en `PLAN.md`. Carlos escribió «T02, T02 y T04»: la segunda «T02» se entiende como T03, que era la que esperaba su aprobación.
- **T03: evidencia local.** Carlos acepta las pruebas ejecutadas en su PC en lugar de los tres trabajos en verde en un pull request de GitHub, porque el proyecto no tiene remoto. Queda anotado también en la entrada de T03.
- El código de T02, T03 y T04 no cambió. Estas notas se llevan a las ramas T05 y T12.

## T05 — Correcciones de la segunda revisión de Codex (22-11-2026)
- Fecha: 2026-11-22
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T05-cursos-al-modelo`, en la carpeta de Carlos. Commit de código `5ca5f83`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
Hallazgos de `revision-codex-original-2.md`:
- **Alta: una copia local de un curso oficial se confundía con él.** La migración 0005 reconocía el curso por el título y por los títulos y posiciones de sus lecciones. Una ruta local con esos mismos datos, pero con sus propios textos, tomaba el slug oficial y `load_courses --force` borraba sus textos.
  - Ahora una ruta recupera el slug oficial solo si conserva todo lo que `load_courses --force` reescribiría: título, área y descripción del curso, y en cada lección oficial la posición, el título y el texto (`body`, el texto plano que guarda `Lesson.save()`).
  - Si coincide en todo, tomarla por oficial no cambia nada de lo que contiene. Si no coincide, los datos no permiten saber de dónde viene: queda como ruta local, con otra dirección, su texto y su avance, y `load_courses` crea el curso oficial aparte.
  - Vale para la primera actualización desde T04 y para la vuelta después de revertir.
  - Se compara también cuando hay posiciones repetidas, que antes de T05 eran posibles.
- **Media: vínculos de las instalaciones con la T05 anterior (`beec6b6`).** Nueva opción `load_courses --relink`.
  - Solo vincula con su curso oficial los recursos históricos (`legacy_resource_titles`) que no abren ninguna ruta.
  - No crea ni reescribe rutas ni lecciones, y no cambia un recurso que ya abre otra ruta.
  - No se puede combinar con `--force`. La carga normal sigue sin tocar los vínculos de un curso que ya existe, así que respeta una desvinculación manual.
- **Media: dirección de un curso oficial.**
  - `LearningPath.clean()` y `save()` rechazan el cambio de slug de una ruta guardada con un slug oficial.
  - En el administrador, el slug de un curso oficial es de solo lectura y no se rellena desde el título. Las rutas locales pueden seguir cambiando el suyo.
- **README.** Se explica `--relink`, que la dirección oficial no se puede cambiar y cómo se reconoce ahora un curso al volver a migrar.
- **Pruebas nuevas (6) y una ajustada.**
  - `test_migrations.LocalCopyOfAnOfficialCourse` prueba la primera actualización desde 0003 y la vuelta tras revertir. La copia local tiene los seis títulos en orden, seis textos propios y la tercera lección completada; en el caso de la reversión se creó antes que el curso oficial, así que tiene el número interno menor. Tras migrar, con la carga normal y con `--force`, comprueba la dirección, la descripción, los seis textos, la lección completada y su texto, y que el curso oficial tiene sus propios textos.
  - `test_course_identity.OfficialAddressIsFixed` prueba el modelo y el formulario de edición del administrador. El campo no aparece, el envío con otra dirección guarda la descripción pero conserva `fundamentos-qa`, la dirección sigue en 200 con el avance y la carga no crea un segundo curso. También comprueba que una ruta local sí puede cambiar su dirección.
  - `HistoricalResources` prueba `--relink` sobre una instalación con la T05 anterior. Hay tres recursos sin vínculo, uno elegido para una ruta local, una descripción y una lección editadas y una lección oficial borrada. Vincula 2 y respeta el resto. Una segunda ejecución vincula 0. Otra prueba comprueba que no se combina con `--force`.
  - Con el código anterior, las pruebas nuevas dan `FAILED (failures=4, errors=1)`.

### Desviaciones respecto a la tarea
- **Prueba existente ajustada.** En `test_reapplying_after_a_revert_recognises_the_official_course`, el curso revertido se creaba con textos de relleno (`body='b'`, descripción `'d'`). Ahora se crea con el área, la descripción y el texto reales del curso, que es lo que deja una reversión. Con la regla nueva, una ruta con textos de relleno es local. Las aserciones no cambiaron.
- **Migración 0005 modificada otra vez.** Solo cambia su lógica de datos. Usa `sanitize_html` y `html_to_text` de `hub/services/courses.py` para calcular el texto esperado de cada lección.
- **Un curso oficial editado y revertido queda local.** Si se cambió la descripción o el texto de una lección oficial y después se revierte a 0003, al volver a migrar esa ruta queda local con sus ediciones, y `load_courses` crea el curso de nuevo. Es la consecuencia de no adivinar el origen. Está en el README.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 113 tests in 51.458s` · `OK`.
- PostgreSQL 16 local (`Iniciar-PostgreSQL.ps1`; modo producción, clave aleatoria, base temporal `cicc_corr2_t05` creada y borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 113 tests in 58.117s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `62 files already formatted` (Ruff 0.17.6).
- **Copia de la demo de Carlos** (en el directorio temporal; el `demo.sqlite3` conservó su huella `333f4566…53ed09`):
  - Partida: 6 rutas, 39 lecciones, 23 con HTML y 3 vínculos.
  - Después de `migrate hub 0003` y `migrate`, los tres cursos recuperaron `fundamentos-qa`, `qa-avanzado` y `certificacion-requerimiento` con los mismos números internos 4, 5 y 6, sin duplicados.
  - `load_courses` → `Rutas creadas: 0; lecciones creadas: 0; reescritas: 0; recursos vinculados: 0`.
  - `load_courses --relink` → `recursos vinculados: 3`.
  - `load_courses --force` → `reescritas: 26`. Quedaron 23 lecciones con HTML y 3 vínculos.

### Preguntas para el arquitecto
- Sigue abierta la de la entrada original: registrar en D4 el veto de Carlos.

### Observaciones
- `--relink` no distingue un recurso histórico desvinculado a propósito de uno que perdió el vínculo en la T05 anterior, porque ambos están vacíos. Por eso es una opción expresa y el README lo advierte.

## T12 — Correcciones de la segunda revisión de Codex (22-11-2026)
- Fecha: 2026-11-22
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T12-paginas-del-menu`, worktree `CICC-local\original\T12`. Merge de T05 `25b8ec8` y commit `262f93d`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Merge de T05** con las correcciones de la segunda revisión (copia local de un curso oficial, `load_courses --relink` y dirección oficial fija) y con las decisiones de Carlos del 22-11-2026 (T02, T03 y T04 `Hecha`; evidencia local en T03). En `hub/models.py`, el control nuevo del slug oficial quedó junto a `clean_learning_path()` de T12. En `BITACORA.md` se conservaron las entradas de ambos lados.
- **Alta: respaldo con números internos de sección distintos.** Al revertir 0009 y volver a aplicarla, las secciones vacías se crean con otro número. Un JSON con esos números fallaba en una instalación recién migrada porque la misma sección ya existía con otro número.
  - `SectionPage` tiene clave natural: `natural_key()` devuelve el slug y su gestor tiene `get_by_natural_key(slug)`. No hay cambio de esquema ni migración nueva.
  - `/backup/` (`hub/views/management.py`) serializa `SectionPage` y `SectionBlock` con claves naturales. Las secciones van sin número interno y cada bloque apunta a su sección por el slug (`"page": ["environment"]`); el autor de la página, por el nombre de usuario. Los demás modelos conservan el formato anterior, así que los respaldos de T04 y T05 se restauran igual.
  - Al restaurar, `loaddata` busca cada sección por su slug y actualiza la que existe, con el número de la instalación nueva. Los bloques llegan a su sección y el HTML se vuelve a sanear como antes. Restaurar el mismo respaldo dos veces no duplica nada.
  - `README.md` lo explica. Un respaldo exportado con la versión anterior de T12 guarda los números internos y hay que volver a exportarlo.
- **Prueba nueva** `test_section_pages.BackupRestoresBySectionSlug`:
  - parte de la demo con teoría y bloques en dos secciones;
  - revierte 0009 y la vuelve a aplicar, y comprueba que cambian números internos;
  - exporta por `/backup/` y vacía el contenido;
  - vuelve a crear las 26 secciones con números nuevos y restaura;
  - compara la teoría, los bloques, el autor, los conteos de contenido, la página de la sección y la búsqueda;
  - restaura de nuevo sin duplicados.
  - Con el código anterior la prueba falla (`FAILED (failures=1)`): el JSON trae el número interno de cada sección.

### Desviaciones respecto a la tarea
- Ninguna. El formato del respaldo cambia solo en las dos tablas de T12.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 144 tests in 75.928s` · `OK`.
- PostgreSQL 16 local (`Iniciar-PostgreSQL.ps1`; modo producción, clave aleatoria, base temporal `cicc_corr2_t12` creada y borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 144 tests in 90.791s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `68 files already formatted` (Ruff 0.17.6).
- **Escenario de Codex con dos bases reales, en SQLite y en PostgreSQL**:
  - *Origen:* `migrate`, `seed_demo` y teoría con dos bloques en `environment` (editada por admin). Después, `migrate hub 0008` y `migrate`: `dashboard` pasó del número 1 al 27, y `environment` siguió en el 3.
  - *Exportación y destino:* se exportó con la vista `/backup/`, 126 objetos. El destino era una base nueva con `migrate` y las 8 cuentas y grupos del origen.
  - *Con la corrección:* `loaddata` → `Installed 126 object(s) from 1 fixture(s)` en ambos motores. El destino conserva sus números (`dashboard` = 1), 26 secciones y los mismos 32 recursos, 6 rutas, 39 lecciones y 2 bloques. La teoría, el origen `admin` y el autor `admin` llegaron, más la entrada de auditoría de la exportación.
  - *En la base SQLite restaurada:* el administrador abrió las 26 páginas con 200. `/p/environment/` muestra el bloque y la búsqueda de «ónice» lo encuentra.
  - *Control con el código anterior (`f5e4b1b`, extraído con `git archive` a una carpeta temporal):* el mismo procedimiento falla como en la revisión. SQLite: `Could not load hub.SectionPage(pk=27): UNIQUE constraint failed: hub_sectionpage.slug`. PostgreSQL: `duplicate key value violates unique constraint "hub_sectionpage_slug_key"` · `Key (slug)=(dashboard) already exists.`. El destino queda sin contenido.
  - Las bases temporales de PostgreSQL se borraron.

### Preguntas para el arquitecto
- Ninguna.

## Decisiones de Carlos — 23-11-2026
- **`main` avanza hasta T04.** Carlos aprobó fusionar T01 a T04 en `main`, solo en local. Como cada tarea salía de la anterior, `main` avanzó de `ea61b75` a `1eb7c72` sin commits de fusión. No se hizo `push`.
- **T06 empieza antes de que T05 y T12 estén aprobadas.** Se construye encima de T12, que ya tiene T05, porque las tres agregan migraciones y T12 decide qué rol ve cada página del menú. Si la revisión de T05 o T12 pide cambios, se llevan a T06.
- **Como máximo dos tareas sin aprobar a la vez.** T07 empieza cuando Carlos apruebe T05 y T12; T08, cuando apruebe T06; y así hasta T10. T11 espera a todas.

## T06 — Roles, permisos y administrador
- Fecha: 2026-11-23
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T06-roles-y-permisos`, creada desde `tarea/T12-paginas-del-menu` (`d8f3ca0`) por decisión de Carlos, en `CICC-local\original\T06`. Commit de código `0fb8817`. Sin publicar.
- Estado: En revisión

### Qué se hizo
- **Permisos nuevos** (`hub/models.py`, migración `0010`): `view_reports` en `Attempt` («Puede ver reportes globales») y `export_backup` en `Audit` («Puede exportar el respaldo de contenido»). Índice `hub_audit_created_idx` sobre `Audit.created`.
- **Migración de datos `0011`**: crea los dos permisos, porque Django solo los crea al terminar `migrate`. Da `view_reports` a todo grupo con `view_audit` y `export_backup` al grupo `Administrador` si existe. Al revertir, quita los dos permisos de todos los grupos.
- **`GATES` y vistas** (`hub/permissions.py`, `hub/views/management.py`): `reports` y `/report.xlsx` → `hub.view_reports`; `audit` → `hub.view_audit`; `backups` y `/backup/` → `hub.export_backup`.
- **`bootstrap_roles`** (`hub/services/roles.py`, `hub/management/commands/bootstrap_roles.py`): crea o actualiza los cuatro grupos con la matriz de la tarea. No crea usuarios ni toca otros grupos. Si falta un permiso, termina con un error que pide ejecutar `migrate`.
- **`seed_demo`**: sin `CICC_DEMO` lanza `CommandError` antes de escribir nada. Usa `bootstrap_roles` para los roles; el resto no cambió.
- **Administrador** (`hub/admin.py`):
  - `Resource` tiene columnas, filtros, búsqueda y versiones en línea.
  - `Assessment` tiene preguntas en línea, y `Question` tiene su propia pantalla. El formulario de Django ejecuta `Question.clean()` al validar.
  - `Attempt`, `Audit` y `Progress` son de solo lectura: no se agregan ni se cambian, y solo un superusuario los borra. Tienen columnas, filtro y jerarquía por fecha y búsqueda por usuario.
- **README**: `bootstrap_roles` en la instalación con PostgreSQL, tabla de roles y cómo actualizar desde una versión anterior a T06.
- **Pruebas**: `hub/tests/test_roles.py` tiene 15 pruebas: la matriz, la separación de permisos, `bootstrap_roles`, `seed_demo` fuera de la demo, la instalación sin cuentas demo, el administrador y la migración de datos con su reversión.

### Desviaciones respecto a la tarea
- **El Editor conserva `view_sectionpage` y `change_sectionpage`.** La matriz de la tarea es anterior a T12, que dio esos permisos al Editor para escribir la teoría de las páginas del menú. Sin ellos, Diego pierde «Editar contenido» y fallan las pruebas de T12. Ver la pregunta para el arquitecto.
- **Dos pruebas más cambian por el mismo comportamiento autorizado.** Además de `test_excel_and_backup`, `ALLOWED_BY_ROLE` de `test_pages.py` y de `test_queries.py` quita `backups` a `lucia`: es el mismo cambio, el Evaluador recibe 403 en Respaldos.
- **Ayudante `hub/tests/demo.py`.** Las pruebas en PostgreSQL corren en modo producción, donde `seed_demo` ahora se niega. Las diez llamadas a `call_command('seed_demo')` de las pruebas pasan por un ayudante que activa `CICC_DEMO` solo mientras se cargan los datos. Ninguna aserción cambió.
- **El Administrador ya no tiene todos los permisos de la base.** Antes `seed_demo` le daba también los de `admin`, `contenttypes` y `sessions`. Ahora tiene solo los de `hub` y `auth`, como pide la tarea. En la copia de la demo pasa de 62 a 58 permisos. `admin` es superusuario y no lo nota.
- **`Progress` tampoco se borra salvo superusuario.** La tarea dice «solo lectura», y se usó la misma regla que en `Attempt` y `Audit`.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 159 tests in 90.528s` · `OK`.
- PostgreSQL 16 local (`Iniciar-PostgreSQL.ps1`; modo producción, clave aleatoria, base de pruebas temporal): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 159 tests in 110.711s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `71 files already formatted`.
- Con el código de T12, las pruebas ajustadas dan `FAILED (failures=2)` (`test_excel_and_backup` y `test_status_codes_by_role`). `test_roles.py` no carga con el código anterior, porque `hub.services.roles` no existe.
- **Criterios de aceptación, a mano, en PostgreSQL** (base temporal `cicc_t06_manual`, creada y borrada; sin `CICC_DEMO`):
  - `migrate` y luego `seed_demo` → `CommandError: seed_demo crea cuentas con contraseña conocida y solo se ejecuta en el modo de demostración (CICC_DEMO=1)…`. Después había 0 usuarios, 0 grupos y 0 recursos.
  - `bootstrap_roles` → `Roles creados: Participante, Editor, Evaluador, Administrador; actualizados: ninguno.` La segunda vez → `Roles creados: ninguno; actualizados: …`.
  - `createsuperuser --noinput` creó un único usuario, `responsable`. Inició sesión y abrió `/p/dashboard/`, `/p/reports/`, `/p/audit/`, `/p/backups/` y `/admin/hub/audit/` con 200. `POST /backup/` → 200.
- **Copia de la demo de Carlos** (`demo.sqlite3` en 0007; el original conservó su huella `333f4566e875e09a`):
  - Antes: Administrador y Evaluador con `view_audit`.
  - `migrate` aplicó de 0008 a 0011. El Evaluador quedó con `view_audit` y `view_reports`, y el Administrador recibió además `export_backup`.
  - `lucia`: reportes 200, auditoría 200, respaldo 403. `admin`: 200 en los tres. `ana`: 403 en los tres.
  - Después, `seed_demo` dejó al Editor con 14 permisos, al Evaluador con 8 y al Administrador con 58.

### Preguntas para el arquitecto
- ¿Se agregan `view_sectionpage` y `change_sectionpage` del Editor a la matriz de T06 y a D11? Se conservaron por T12.
- Sigue abierta la de T05: registrar en D4 el veto de Carlos.

### Observaciones
- `ResourceVersion` y `Lesson` siguen registrados sin configuración, como antes, porque la tarea no los menciona. También se editan en línea desde `Resource` y `LearningPath`.
- Un Evaluador ve `Audit` en el administrador, solo para leer, porque tiene `view_audit`. No ve `Attempt`, porque no tiene `view_attempt`; los intentos los consulta en Reportes.

## T05 — Correcciones de la tercera revisión de Codex (23-11-2026)
- Fecha: 2026-11-23
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T05-cursos-al-modelo`, en la carpeta de Carlos. Commit de código `3f8333f`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
Hallazgos de `revision-codex-original-3.md` que tocan T05:
- **Alta: ejercicios propios junto a las lecciones oficiales.** Una ruta con las seis lecciones oficiales y dos ejercicios en la posición 0 recibía la dirección oficial. Al renumerar, los ejercicios pasaban a las posiciones 1 y 2, y `load_courses --force` los reescribía con el texto oficial.
  - Ahora cada posición del curso debe tener una sola lección, la oficial.
  - Solo se admiten lecciones propias **después** de la última lección oficial, porque ahí conservan su número y `--force` no las toca.
  - Una lección propia antes de la última, o una posición repetida, deja la ruta como local.
- **Alta: al revertir, la dirección oficial pasaba a una copia.** Si dos rutas cumplían la regla, la tomaba la de número interno menor, que podía ser una copia creada antes que el curso.
  - Ahora, con dos o más candidatas, ninguna toma la dirección. `load_courses` crea el curso aparte, y el avance sigue en su ruta.
  - El respaldo hecho antes de revertir ya se puede restaurar justo después de migrar, como indica el README: devuelve la dirección y el avance al curso correcto.
- **Media: recurso propio con el título de uno histórico.** `link_legacy_resources` reconocía el recurso por título y vínculo vacío.
  - Ahora, si hay más de un recurso con ese título, no vincula ninguno. Vale para la carga normal, `--force` y `--relink`.
  - `load_courses` avisa: «Hay más de un recurso titulado «…»: no se vinculó ninguno. Elige en el administrador cuál abre su curso.»
- **Media: cambio en lote de la dirección oficial.** Nuevo `LearningPathQuerySet`.
  - `update(slug=…)` rechaza cambiar una dirección oficial o dársela a otra ruta. `bulk_update(…, ['slug'])` aplica las mismas reglas que `save()`.
  - Las rutas locales y los demás campos se siguen actualizando en lote.
- **Alta (en T05 y T12): respaldo con cuentas numeradas de otra forma.** `backup_json()` guarda en `Progress`, `Attempt` y `Audit` a la persona por su nombre de usuario (clave natural de `User`), con `select_related('user')`.
  - Si falta la cuenta, `loaddata` se detiene sin aplicar nada.
  - Un respaldo anterior, con números, se sigue cargando.
- **README.** Se explican la regla nueva al revertir, el aviso de títulos repetidos y el requisito de las cuentas al restaurar. Un respaldo anterior al 23-11-2026 conviene volver a exportarlo.

### Desviaciones respecto a la tarea
- **Migración 0005 modificada otra vez.** Solo cambia su lógica de datos. Las bases que ya la aplicaron no se ven afectadas.
- **Un curso oficial con una lección propia antes de la última, o con dos candidatas, queda local al volver a migrar.** Es la consecuencia de no adivinar el origen, y está en el README.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 126 tests in 79.440s` · `OK`.
- PostgreSQL 16 local (modo producción, clave aleatoria, base de pruebas temporal): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 126 tests in 79.336s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `63 files already formatted`.
- **Pruebas nuevas** (`hub/tests/test_codex_review_3.py`, 13), una o más por hallazgo:
  - Con el código anterior, las de los hallazgos de cursos, recursos y cambio en lote dan `FAILED (failures=7)`.
  - Las del respaldo, con el `backup_json` anterior, dan `FAILED (failures=2)`.
- **Copia de la demo de Carlos** (en `CICC-local\tmp-t05-demo`, borrada al terminar; el `demo.sqlite3` conservó su huella `333f4566e875e09a`):
  - Partida: 6 rutas, 39 lecciones, 23 con HTML y 3 vínculos.
  - `migrate hub 0003` y `migrate`: los tres cursos recuperaron `fundamentos-qa`, `qa-avanzado` y `certificacion-requerimiento` con los números 4, 5 y 6.
  - `load_courses` → 0 en todo. `--relink` → `recursos vinculados: 3`. `--force` → `reescritas: 26`.
  - Quedaron 23 lecciones con HTML y 3 vínculos.

### Preguntas para el arquitecto
- Sigue abierta: registrar en D4 el veto de Carlos.

### Observaciones
- El hallazgo de Codex sobre el texto plano que queda vacío al guardar una lección con `<p> </p>` es previo a T05 (`Lesson.save()`) y no se cambió.

## T12 — Correcciones de la tercera revisión de Codex (23-11-2026)
- Fecha: 2026-11-23
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T12-paginas-del-menu`, en `CICC-local\original\T12`. Merge de T05 con las correcciones: `9553baf`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Correcciones de T05.** Llegan con el merge `9553baf`: los ejercicios propios, la dirección oficial al revertir, los títulos repetidos, el cambio en lote y el respaldo por nombre de usuario. Ver la entrada de T05 del mismo día.
- **Alta: avances, notas y auditoría asignados a otra cuenta.** El conflicto del merge en `hub/views/management.py` se resolvió así:
  - `SectionPage` y `SectionBlock` siguen con su clave natural, como en la segunda corrección.
  - `Progress`, `Attempt` y `Audit` guardan a la persona por su nombre de usuario.
  - El autor de una página ya se guardaba por nombre.
- **Baja: una consulta por bloque al exportar.** `backup_json()` carga junto con cada fila lo que necesita para escribir su clave: la página del bloque, el autor de la página y la persona del avance, del intento o de la auditoría (`RELATED`, con `select_related`). El número de consultas ya no crece con las filas.
- **Pruebas nuevas** (`hub/tests/test_backup_queries.py`, 2):
  - 50 bloques, 20 avances y 20 intentos no agregan consultas al respaldo.
  - Restauración con las cuentas creadas en otro orden: el avance y el intento vuelven a Ana, la página a Diego como autor, y el bloque se ve en `/p/glossary/`.
  - Las 13 pruebas de T05 (`test_codex_review_3.py`) también corren en T12.

### Desviaciones respecto a la tarea
Ninguna.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 159 tests in 97.353s` · `OK`.
- PostgreSQL 16 local (modo producción, clave aleatoria, base de pruebas temporal): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 159 tests in 118.073s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `70 files already formatted`.
- Con el `backup_json` anterior, `test_backup_queries` da `FAILED (failures=2)`: `62 != 12` consultas, y el avance de Ana restaurado a nombre de Diego (`'diego' != 'ana'`).

### Preguntas para el arquitecto
Ninguna nueva.

### Observaciones
- La restauración se probó dentro de la suite en los dos motores, no con dos bases reales separadas como hizo Codex.

## T06 — Integración de las correcciones de la tercera revisión de Codex (23-11-2026)
- Fecha: 2026-11-23
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T06-roles-y-permisos`, en `CICC-local\original\T06`. Merge de T12 (`5e6f256`) en T06. Sin publicar.
- Estado: En revisión

### Qué se hizo
- Merge de T12, que trae las correcciones de T05 y de T12 de la tercera revisión de Codex. Solo hubo conflicto en esta bitácora: se conservaron todas las entradas.
- Las pruebas nuevas `test_codex_review_3.py` y `test_backup_queries.py` cargan la demo con el ayudante `hub/tests/demo.py` de T06, para que también corran en modo producción.

### Desviaciones respecto a la tarea
Ninguna. El código de T06 no cambió.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 174 tests in 105.855s` · `OK`.
- PostgreSQL 16 local (modo producción, clave aleatoria, base de pruebas temporal): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 174 tests in 115.405s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `74 files already formatted`.

### Preguntas para el arquitecto
Las de la entrada de T06.

### Observaciones
Ninguna.

## Decisiones de Carlos — 24-11-2026
Tras la cuarta revisión de Codex (`revision-codex-original-4.md`):
- **D4: veto registrado.** Carlos confirmó que su veto del 21-11-2026 se anote en D4. Queda en `ARQUITECTURA-OBJETIVO.md`, bajo D4. Se cierra la pregunta abierta de T05.
- **T06: el avance es de solo lectura para todos.** Nadie borra un avance (`Progress`) desde el administrador, tampoco el superusuario. Se corrige en T06.
- **T06: el Editor sigue editando la teoría de las páginas del menú.** Conserva `view_sectionpage` y `change_sectionpage`. Se anota en la matriz de T06 y en D11.

## T05 — Correcciones de la cuarta revisión de Codex (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T05-cursos-al-modelo`, en la carpeta de Carlos. Commit de código `4d964f8`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
Hallazgos de `revision-codex-original-4.md` que tocan T05:
- **Alta: una base ya migrada perdía ejercicios con `--force`.** La 0005 anterior pudo dar la dirección oficial a una ruta con ejercicios en la posición 0 y renumerarla: los ejercicios quedaron en 1 y 2, y las lecciones oficiales en 3 a 8.
  - Ahora `load_courses` comprueba cada curso antes de tocarlo (`shifted_lessons`). Si una lección oficial, por su título, está fuera de su posición, no reescribe ni crea ninguna lección de ese curso, ni siquiera con `--force`.
  - El comando avisa: «“…” tiene lecciones oficiales fuera de su posición…: ordénalas en el administrador y vuelve a ejecutar el comando». Una vez ordenadas, `--force` vuelve a funcionar y los ejercicios, ya después de la última lección oficial, no se tocan.
- **Alta: un curso editado cedía su dirección a la copia.** Con la copia creada antes (seis lecciones intactas y una séptima) y una lección oficial editada, solo la copia cumplía la regla.
  - Ahora, si otra ruta del mismo título conserva alguna lección oficial intacta, ninguna toma la dirección. Una copia con todos sus textos propios sigue sin impedir que se reconozca el curso (las pruebas de las revisiones anteriores no cambiaron).
- **Alta: la recuperación fallaba según el orden de creación.** El respaldo listaba las rutas por posición; al restaurar, la copia pedía `fundamentos-qa-2` mientras el curso todavía la ocupaba.
  - Ahora `backup_json()` guarda cada modelo por número interno, el mismo orden en que la migración reparte las direcciones locales. Al restaurar en la misma base, cada dirección se libera antes de que otra ruta la recupere.
  - Se probó en los dos órdenes, con y sin edición: el curso vuelve a «1 de 6» con su avance y su edición.
  - El README da las dos formas comprobadas: en la misma base justo después de migrar, o en una base nueva (`migrate`, cuentas, `loaddata`), siempre antes de `load_courses`. Un respaldo anterior al 24-11-2026 conviene restaurarlo en una base nueva.
- **Media: una expresión podía dar una dirección reservada.** `LearningPathQuerySet.update()` comprueba ahora el slug que queda guardado, dentro de una transacción. Si una ruta cambia una dirección oficial o toma una, se deshace todo el cambio. Los valores literales se siguen comprobando antes.
- **Media: un recurso histórico renombrado.** Si algún recurso ya abre el curso, `link_legacy_resources` no vincula otro. El aviso de títulos repetidos se mantiene.
- **Baja: `bulk_update` con un iterador.** Se convierte en lista antes de comprobarlo.
- **D4.** Se anota el veto de Carlos (decisión del 21-11-2026) en `ARQUITECTURA-OBJETIVO.md`.

### Desviaciones respecto a la tarea
- **Migración 0005 modificada otra vez.** Solo cambia su lógica de datos. Las bases que ya la aplicaron no se ven afectadas; para ellas está la protección de `load_courses`.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 136 tests in 132.655s` · `OK`.
- PostgreSQL 16.16 local (modo producción, clave aleatoria, base temporal `cicc_rev4_t05` borrada al terminar): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 136 tests in 133.337s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `64 files already formatted`.
- **Pruebas nuevas** (`hub/tests/test_codex_review_4.py`, 10). Con el código anterior: `FAILED (failures=6, errors=1)`. Las otras tres comprueban que lo que ya funcionaba sigue funcionando.
- **Copia de la demo de Carlos** (worktree temporal en `CICC-local\tmp-rev4-t05`, borrado al terminar; el `demo.sqlite3` conservó su huella `333f4566e875e09a`):
  - `migrate hub 0003` y `migrate`: los tres cursos recuperaron su dirección con los números 4, 5 y 6.
  - `load_courses` → 0 en todo. `--relink` → `recursos vinculados: 3`. `--force` → `reescritas: 26`.
  - Quedaron 6 rutas, 39 lecciones, 23 con HTML y 3 vínculos, como al principio.

### Preguntas para el arquitecto
- Ninguna. La de D4 queda resuelta.

### Observaciones
- PostgreSQL local se apagó una vez durante la verificación porque faltaba `datos\postmaster.pid`. Se volvió a arrancar con `Iniciar-PostgreSQL.ps1` y las pruebas se repitieron.

## T12 — Correcciones de la cuarta revisión de Codex (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T12-paginas-del-menu`, en `CICC-local\original\T12`. Merge de T05 con las correcciones: `b6c84ac`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Correcciones de T05.** Llegan con el merge `b6c84ac`: ejercicios de bases ya migradas, curso editado frente a copia, recuperación en los dos órdenes, expresiones en `update()`, recurso histórico renombrado e iteradores en `bulk_update()`. Ver la entrada de T05 del mismo día.
- **Baja: conflicto de integración en el README.** La sección de recuperación tenía marcas de Git del merge `9553baf` y dos versiones del mismo párrafo. Queda una sola: el párrafo de las páginas de sección y la guía de T05 para revertir y restaurar.
- **Conflicto en `hub/views/management.py`.** `backup_json()` ordena cada modelo por número interno (T05) y conserva `RELATED` con `select_related` (T12): el respaldo sigue sin una consulta por fila.

### Desviaciones respecto a la tarea
Ninguna.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 169 tests in 166.300s` · `OK`.
- PostgreSQL 16.16 local (modo producción, base temporal `cicc_rev4_t12` borrada al terminar): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 169 tests in 190.010s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `71 files already formatted`.
- `test_backup_queries.py` sigue pasando: el número de consultas del respaldo no crece con los bloques.
- **Copia de la demo de Carlos** (worktree temporal `CICC-local\tmp-rev4-t12`, borrado; huella `333f4566e875e09a` sin cambios): `migrate` dejó 6 rutas, 39 lecciones, 23 con HTML, 3 vínculos y 26 páginas. Tras `migrate hub 0003`, `migrate`, `--relink` (3) y `--force` (26), los mismos números. Las 7 pantallas de gestión respondieron 200 al administrador.

### Preguntas para el arquitecto
Ninguna.

## T06 — Correcciones de la cuarta revisión de Codex (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T06-roles-y-permisos`, en `CICC-local\original\T06`. Merge de T12: `9436ee7`. Commit de código `b2dd903`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
Primera revisión de T06 (`revision-codex-original-4.md`):
- **Correcciones de T05 y T12.** Llegan con el merge `9436ee7`, sin conflictos de código. Ver sus entradas del mismo día.
- **Media: se podía borrar el avance (decisión de Carlos: opción A).** `ProgressAdmin.has_delete_permission()` devuelve siempre `False`: nadie borra un avance, tampoco un superusuario. Los intentos y la auditoría conservan la excepción del superusuario que permite la ficha.
- **Media: volver a T12 dejaba permisos de T06.**
  - Al revertir, la 0011 borra `view_reports` y `export_backup` del catálogo. Con ellos desaparecen sus asignaciones a grupos y a cuentas.
  - La 0010 tiene un paso nuevo que solo actúa al revertir y vuelve a borrarlos, porque Django los crea otra vez al terminar `migrate hub 0010`.
  - Al reaplicar, los grupos con `view_audit` y el Administrador los recuperan. Una asignación directa a una cuenta no vuelve.
- **Media: `bootstrap_roles` no siempre detectaba qué faltaba.**
  - El comando comprueba antes que no queden migraciones pendientes. En una base sin tablas dice «La base no está al día: faltan 29 migraciones. Ejecuta migrate.».
  - El Administrador exige `view_reports` y `export_backup`. Si falta uno, el comando termina con error y no cambia ningún grupo.
  - La comprobación de migraciones está en el comando y no en `bootstrap_roles()`, porque `seed_demo` lo usa también dentro de las pruebas de migración.
- **Matriz y D11 (decisión de Carlos).** La matriz de `tareas/T06-roles-y-permisos.md` y D11 en `ARQUITECTURA-OBJETIVO.md` incluyen `view_sectionpage` y `change_sectionpage` del Editor. La ficha dice que nadie borra el avance.
- **README.** Explica qué pasa al revertir los permisos, el aviso de `bootstrap_roles` y las reglas de borrado.

### Desviaciones respecto a la tarea
- **Migración 0010 modificada.** Se le agregó un paso que solo actúa al revertir y la dependencia de `auth`. Las bases que ya la aplicaron no cambian.
- **Prueba de T12 ajustada en T06.** En `test_section_pages.test_backup_after_reapplying_0009_restores_on_a_fresh_installation`, la demo se carga con la base al día y no en 0009. En 0009 ya no existen los permisos de T06 que usa `seed_demo`. Las aserciones no cambiaron.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 191 tests in 216.046s` · `OK`.
- PostgreSQL 16.16 local (modo producción, base temporal `cicc_rev4_t06` borrada al terminar): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 191 tests in 225.269s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `76 files already formatted`.
- **Pruebas nuevas** (`hub/tests/test_codex_review_4_roles.py`, 7). Con el código anterior: `FAILED (failures=6, errors=1)`.
- **Copia de la demo de Carlos** (worktree temporal `CICC-local\tmp-rev4-t06`, borrado; huella `333f4566e875e09a` sin cambios):
  - En una base vacía, `bootstrap_roles` respondió «La base no está al día: faltan 29 migraciones. Ejecuta migrate.».
  - De 0007 a la última migración y `bootstrap_roles`: Participante 0, Editor 14, Evaluador 8 y Administrador 58 permisos. Los dos permisos nuevos están en el catálogo.
  - `migrate hub 0009`: el catálogo queda sin los dos permisos. Administrador 56 y Evaluador 7.
  - Al reaplicar y ejecutar `bootstrap_roles`, otra vez 0, 14, 8 y 58.

### Preguntas para el arquitecto
- Ninguna. Las dos de T06 quedan resueltas por Carlos.

## Decisión de Carlos — 24-11-2026 (tras la quinta revisión de Codex)
- **Opción 2.** Tras `revision-codex-original-5.md`, Carlos decidió corregir lo grave y lo que afecta al uso normal, y dejar el resto anotado como límites conocidos en el README. Son estos:
  - restaurar en la misma base con direcciones propias cruzadas: se restaura en una base nueva;
  - `--relink` cuando otro recurso ya abre el curso: se asigna en el administrador;
  - `update()` desde código con una ruta creada al mismo tiempo desde otra conexión.

## T05 — Correcciones de la quinta revisión de Codex (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T05-cursos-al-modelo`, en la carpeta de Carlos. Commit de código `2ea3b72`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Alta: un ejercicio completado se convertía en una semana oficial.** `shifted_lessons` reconoce ahora la lección oficial por su título **o por su texto**. Con la semana 6 renombrada en la posición 7 y un ejercicio en la 6, el curso queda protegido y `load_courses` avisa. Una vez movido el ejercicio después del curso, `--force` repone la semana 6.
- **Alta: la copia heredaba la dirección al revertir.** La 0005 deja todas las rutas locales si cualquier otra ruta, se llame como se llame, conserva el título o el texto de una lección oficial en su posición. Cubre el curso renombrado y el curso con sus seis textos editados. En ambos casos, el respaldo restaurado en la misma base devuelve **1 de 6**.
- **Media: reordenar desde el administrador daba error 500.** `LearningPathAdmin.save_formset()` lleva antes a posiciones libres las lecciones que cambian de posición. Después cada una recibe la suya, en un solo guardado.
- **Baja: una práctica con el título de una semana bloqueaba la carga.** No cuenta como desplazada si esa semana ya está en su lugar. La semana que falta se crea.
- **Límites conocidos** (decisión de Carlos, opción 2): están en el README.

### Desviaciones respecto a la tarea
- **Migración 0005 modificada otra vez.** Solo cambia su lógica de datos.
- **Prueba existente ajustada.** En `test_migrations.test_reapplying_after_a_revert_keeps_the_local_copy_apart`, la copia conserva los títulos oficiales. Con la regla nueva, el curso no se reconoce y `load_courses` lo crea aparte. La prueba espera ahora que el curso anterior no tome la dirección oficial, y tres rutas en lugar de dos. Las comprobaciones de la copia (textos, avance y dirección `fundamentos-qa-2`) no cambiaron.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 142 tests in 125.250s` · `OK`.
- PostgreSQL 16.16 local (base temporal borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 142 tests in 127.356s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `65 files already formatted`.
- **Pruebas nuevas** (`hub/tests/test_codex_review_5.py`, 6). Con el código anterior: `FAILED (failures=4, errors=1)`. La sexta comprueba que `--force` vuelve a funcionar después de ordenar.
- **Copia de la demo de Carlos** (worktree temporal borrado; huella `333f4566e875e09a` sin cambios): tras `migrate hub 0003` y `migrate`, los tres cursos recuperaron su dirección (4, 5 y 6). `--relink` → 3. `--force` → 26. Quedaron 6 rutas, 39 lecciones, 23 con HTML y 3 vínculos.

## T12 — Correcciones de la quinta revisión de Codex (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T12-paginas-del-menu`, en `CICC-local\original\T12`. Merge de T05: `5b18195`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Correcciones de T05.** Llegan con el merge `5b18195`: semanas reconocidas por título o texto, curso renombrado o reescrito al revertir, reordenación en un solo guardado, práctica con título repetido y límites conocidos (opción 2 de Carlos). Ver la entrada de T05 del mismo día.
- **Conflictos.** En `hub/admin.py` se juntaron las importaciones `Count` (T12) y `Max` (T05). En el README se conservó el párrafo de las páginas de sección y la guía nueva de T05. Queda una sola guía de recuperación.

### Desviaciones respecto a la tarea
Ninguna.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 175 tests in 162.975s` · `OK`.
- PostgreSQL 16.16 local (base temporal borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 175 tests in 176.031s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `72 files already formatted`.
- README: una sola sección «Revertir las migraciones de cursos», un solo «Límites conocidos» y ninguna marca de conflicto.

## T06 — Correcciones de la quinta revisión de Codex (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T06-roles-y-permisos`, en `CICC-local\original\T06`. Merge de T12: `060ddd3`. Commit de código `649f89c`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Correcciones de T05 y T12.** Llegan con el merge `060ddd3`. Solo hubo conflicto en la bitácora; se conservaron las entradas de ambos lados.
- **Alta: quitar una lección desde su ruta borraba su avance.** `Progress.lesson` pasa a `on_delete=PROTECT` (migración `0012_progress_protects_lesson`).
  - Al marcar «Eliminar» en una lección con avances, el formulario de la ruta muestra el error de objetos protegidos de Django y no guarda nada.
  - Borrar la lección o la ruta tampoco borra avances.
  - Una lección sin avances se sigue quitando.
- **Media: una base con la 0010 original no se podía actualizar.** Se quitó de la 0010 la dependencia de `auth` 0012 que se había agregado en la cuarta corrección. El paso de reversión solo usa `Permission`, que existe desde la primera migración de `auth`.

### Desviaciones respecto a la tarea
- **Migración nueva 0012** en `Progress` (T05). Es parte de la decisión de Carlos sobre el avance, por eso va en T06. Solo cambia la regla de borrado: en la base no se crea ni se quita ninguna columna.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 201 tests in 181.113s` · `OK`.
- PostgreSQL 16.16 local (base temporal borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 201 tests in 205.968s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `78 files already formatted`.
- **Pruebas nuevas** (`hub/tests/test_codex_review_5_roles.py`, 4). Con el código anterior: `FAILED (failures=2)`, las del formulario de la ruta y la actualización desde la 0010 original. Las otras dos comprueban que el borrado de la lección o la ruta sigue impedido y que una lección sin avances se puede quitar.
- **Copia de la demo de Carlos** (worktree temporal borrado; huella `333f4566e875e09a` sin cambios):
  - Migración completa y `bootstrap_roles`: 6 rutas, 39 lecciones, 26 páginas y 0, 14, 8 y 58 permisos.
  - `migrate hub 0009`: catálogo sin los dos permisos.
  - `migrate hub 0003` y `migrate`, `--relink` (3), `--force` (26) y `bootstrap_roles`: otra vez 0, 14, 8 y 58, y los mismos datos.

## Decisión de Carlos — 24-11-2026 (tras la sexta revisión de Codex)
- **Opción 1: dejar de adivinar.** Tras `revision-codex-original-6.md`, Carlos eligió cambiar el diseño en lugar de seguir con parches:
  - al revertir, la 0005 ya no reconoce ningún curso;
  - `--force` solo reescribe lecciones con marca de «lección oficial».
- Se corrigen también los tres hallazgos sencillos: reutilizar un puesto en el mismo guardado, la posición máxima y el aviso de T06 en español.

## T05 — Correcciones de la sexta revisión de Codex: no adivinar (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T05-cursos-al-modelo`, en la carpeta de Carlos. Commit de código `651399e`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Alta: un ejercicio completado se reescribía.** Las variantes que encontró Codex (mismo título que una semana desplazada, semana con título y texto cambiados) venían de reconocer las lecciones por posición, título o texto.
  - Nuevo campo `Lesson.official_key` (migración 0008), con valor «<slug>:<posición oficial>». Solo lo escribe `load_courses` al crear la lección, no se edita en formularios y es único en cada ruta.
  - `--force` reescribe solo lecciones con marca, estén donde estén.
  - Una lección oficial que falta se crea en su posición si está libre. Si la ocupa una lección propia, esa lección se conserva y el comando avisa.
- **Lecciones sin marca.** Son las de instalaciones y respaldos anteriores. La 0008 y `load_courses` marcan solo las idénticas a la oficial (posición, título y texto). Reescribir una lección idéntica no cambia nada, y un ejercicio con texto propio nunca lo es. Las editadas quedan sin marca, y `--force` no las toca.
- **Alta: la copia heredaba la dirección al revertir.** La 0005 ya no reconoce ningún curso: todas las rutas reciben un slug propio. La dirección vuelve restaurando el respaldo hecho antes de revertir. Se probó también con el curso reordenado (caso de la sexta revisión).
- **Media: quitar una lección y reutilizar su puesto daba error 500.** `save_formset()` lleva también a posiciones libres las lecciones marcadas para quitar.
- **Baja: posición máxima.** Las posiciones temporales son los números libres más bajos, no «máximo + 1», así que siempre caben en el campo.
- **Baja: práctica de repaso que impedía recuperar una semana.** Ya no hay detección de lecciones desplazadas: la semana que falta se crea si su posición está libre.
- **README.** La guía de cursos está reescrita: marca de lección oficial, `--force`, revertir y restaurar.

### Desviaciones respecto a la tarea
- **Migración 0005 simplificada** y **migración nueva 0008**. Las bases que ya aplicaron la 0005 no cambian.
- **Pruebas existentes ajustadas al diseño nuevo:**
  - `test_migrations.test_reapplying_after_a_revert_leaves_every_path_local` (antes «…recognises_the_official_course») espera ahora que el curso intacto quede local.
  - `test_codex_review_4` espera el aviso de posición ocupada en lugar del de lecciones desplazadas.
  - `test_codex_review_5.ForceKeepsAnUnrecognisedLesson` usa lecciones con marca.
  - Las comprobaciones de textos y avances no cambiaron.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 151 tests in 100.523s` · `OK`.
- PostgreSQL 16.16 local (base temporal borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 151 tests in 117.809s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `66 files already formatted`.
- **Pruebas nuevas** (`hub/tests/test_codex_review_6.py`, 9). Con el código anterior, 6 de las 8 primeras fallan: `FAILED (failures=2, errors=4)`. La novena, del respaldo sin marcas, se agregó después.
- **Copia de la demo de Carlos** (worktree temporal borrado; huella `333f4566e875e09a` sin cambios):
  - Al migrar desde 0007, las 23 lecciones oficiales quedan marcadas. `load_courses` → 0. `--force` → 26.
  - Respaldo, `migrate hub 0003` y `migrate`: 6 rutas, ninguna oficial, 0 marcas.
  - `loaddata` del respaldo en la misma base: `Installed 97 object(s)`, los tres cursos en sus direcciones (4, 5 y 6), 23 marcas, 23 lecciones con HTML y 3 vínculos. `load_courses` → 0.

## T12 — Correcciones de la sexta revisión de Codex (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T12-paginas-del-menu`, en `CICC-local\original\T12`. Merge de T05: `2d2f92c`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Correcciones de T05.** Llegan con el merge `2d2f92c`: marca de lección oficial, 0005 sin reconocimiento al revertir y posiciones del formulario de la ruta. Ver la entrada de T05 del mismo día.
- **Migración de unión `0010_merge_lesson_official_key`.** La 0008 nueva de T05 y las 0008 y 0009 de T12 salen de 0007. La unión no tiene operaciones. Una base con T12 ya aplicada solo añade la 0008 de T05.
- **Conflictos.** En `hub/admin.py`, T05 ya no usa `Max` y se conserva `Count` de T12. En el README se conservaron el párrafo de las páginas de sección y la guía nueva de T05.

### Desviaciones respecto a la tarea
- La migración de unión, necesaria porque T05 y T12 agregaron migraciones en paralelo.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 184 tests in 157.697s` · `OK`.
- PostgreSQL 16.16 local (base temporal borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 184 tests in 198.733s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `73 files already formatted`.
- **Actualización de una base con T12 anterior** (copia de la demo, worktrees temporales borrados; huella `333f4566e875e09a` sin cambios):
  - Con `30415f2`, la copia quedó en 0009.
  - Con la versión nueva, `migrate` aplicó `0008_lesson_official_key` y `0010_merge_lesson_official_key`.
  - Resultado: 26 páginas, 6 rutas y 23 lecciones oficiales marcadas.

## T06 — Correcciones de la sexta revisión de Codex (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T06-roles-y-permisos`, en `CICC-local\original\T06`. Merge de T12 con el aviso en español: `ccd2370`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Correcciones de T05 y T12.** Llegan con el merge `ccd2370`: marca de lección oficial, 0005 sin reconocimiento y posiciones del formulario. Solo hubo conflicto en la bitácora; se conservaron las entradas de ambos lados.
- **Migración de unión `0013_merge_t12_lesson_official_key`.** Une la rama de T12 (la 0008 de T05 y la 0010 de unión) con la 0012 de T06. No tiene operaciones.
- **Baja: aviso con nombres internos.** Migración `0014_spanish_names_lesson_progress`: `Lesson` se llama «lección» y `Progress` «avance». Un avance se describe como «ana completó «Semana 1 …»». El formulario de la ruta ya no muestra «Progress object (1)».

### Desviaciones respecto a la tarea
- Dos migraciones más (0013 y 0014). La 0013 es necesaria porque T05, T12 y T06 agregaron migraciones en paralelo. La 0014 solo cambia nombres visibles y no toca la base.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 214 tests in 209.327s` · `OK`.
- PostgreSQL 16.16 local (base temporal borrada): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 214 tests in 232.444s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `80 files already formatted`.
- **Prueba nueva** (`hub/tests/test_codex_review_6_roles.py`): el aviso menciona «avance» y «alumna completó «A»», y no «Progress object».
- **Actualización de una base con la T06 anterior** (copia de la demo, worktrees temporales borrados; huella `333f4566e875e09a` sin cambios):
  - Con `80fcf9f`: `migrate` y `bootstrap_roles`.
  - Con la versión nueva, `migrate` aplicó 0008, 0010 (unión), 0013 y 0014. Resultado: 26 páginas, 23 lecciones marcadas y 0, 14, 8 y 58 permisos.
  - `migrate hub 0009` y vuelta: los mismos números.

## T05 — Revisión completa de pendientes (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T05-cursos-al-modelo`, en la carpeta de Carlos. Sin publicar.
- Estado: En revisión

### Qué se corrigió
Revisión pedida por Carlos para no dejar pendientes:
- **Ayuda de `load_courses`.** Decía «por slug y posición». Ahora describe la marca de lección oficial, también en `--force`.
- **`ARQUITECTURA-OBJETIVO.md`.** La tabla de modelos incluye `Lesson.official_key`.
- **Pruebas sin efecto.**
  - Se quitó `test_codex_review_4.test_after_ordering_the_lessons_force_works_again`. Con el diseño nuevo pasaba sin comprobar nada; lo cubren las pruebas de `test_codex_review_6.py`.
  - `test_codex_review_5.PracticeWithARepeatedTitle` comprueba el aviso nuevo en lugar del que ya no existe.

### Criterios de aceptación de la ficha
- [x] El `grep` de títulos solo encuentra `seed_demo.py`, pruebas y los `course.json`. Esos `course.json` llevan `legacy_resource_titles` por el veto de Carlos a D4, anotado en la corrección de la primera revisión.
- [x] Las plantillas trasladadas ya no existen.
- [x] Las migraciones se aplican sobre una copia de `demo.sqlite3` sin perder rutas, lecciones ni progreso, y se revierten. Tras revertir, los cursos se recuperan con el respaldo (decisión de Carlos).
- [x] Pruebas en SQLite y PostgreSQL.
- [ ] **Comparación visual de una lección de cada curso contra `main`: pendiente de Carlos.** El texto de cada lección coincide con su archivo (`test_each_lesson_text_matches_its_original_file`).
- **Desviación del paso 4.** `load_courses` identifica las lecciones por su marca y no por `slug` y `position` (decisión de Carlos, 24-11-2026).

### Estado de observaciones anteriores
- **Resueltas:**
  - «ID fijo en la plantilla de importación» (T02) se corrigió en T03.
  - «Insignia ajena» (T03) se corrigió en T03.
  - «`updated_by` como id de usuario» (T12) se resolvió en la tercera revisión: el respaldo guarda las personas por nombre de usuario.
- **Superadas por el diseño nuevo:**
  - «Ruta local mezclada con el curso» y «título editado y reversión» (22-11-2026). Una lección propia sin marca ya no se reescribe con `--force`. Al revertir no se reconoce ningún curso.
- **Siguen abiertas:**
  - `<p> </p>` deja el texto plano vacío (`Lesson.save()`, anterior a T05).
  - `ARQUITECTURA.md` y `CAMBIOS-CICC.md` describen la versión anterior (T11).
  - Las vistas fuera de `/p/` no se miden en consultas (T04).

## T06 — Revisión completa de pendientes (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T06-roles-y-permisos`, en `CICC-local\original\T06`. Merge de T12: `b1cc9b9`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Correcciones de T05 y T12.** Llegan con el merge `b1cc9b9`: la ayuda de `load_courses`, `ARQUITECTURA-OBJETIVO.md` y las pruebas limpiadas.
- **Tabla de Usuarios (observación abierta desde T04).** Mostraba «Administrador» a cualquier cuenta sin grupo. Ahora muestra el grupo; si no hay, «Superusuario» o «Sin rol». Es parte de T06 porque los roles reales son de esta tarea.
- **Prueba duplicada.** `test_codex_review_6_roles.py` heredaba y volvía a ejecutar cuatro pruebas de otro módulo. Ahora tiene su propio caso, con las pruebas del aviso en español y de la tabla de Usuarios.

### Criterios de aceptación de la ficha
- [x] Base vacía sin `CICC_DEMO`: `migrate`, `bootstrap_roles` y `createsuperuser` dejan un sistema utilizable sin cuentas demo (`test_production_setup_without_demo_accounts`; probado a mano en PostgreSQL en la entrada original).
- [x] `seed_demo` sin `CICC_DEMO=1` termina con error y no escribe nada (`SeedDemoOutsideDemo`).
- [x] Solo el Administrador o un superusuario descargan el respaldo (`AccessMatrix`).
- [x] El administrador de `Attempt` y `Audit` no ofrece agregar ni guardar (`test_no_add_or_save_buttons_for_attempts_audit_and_progress`). Por decisión de Carlos, tampoco permite borrar un avance.
- [x] Pruebas en SQLite y PostgreSQL.

### Estado de observaciones anteriores
- **Resuelta:** «Editor y permisos de teoría». Está en la matriz y en D11 (decisión de Carlos).
- **Siguen como estaban, sin necesidad de cambio:**
  - `ResourceVersion` y `Lesson` se registran sin configuración propia, porque la ficha no los pide.
  - El Evaluador ve `Audit` en modo lectura.


## T05 — Correcciones de la séptima revisión de Codex (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T05-cursos-al-modelo`, en la carpeta de Carlos. Commit de código `6ee00de`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
Hallazgos de `revision-codex-original-7.md` (Carlos aprobó corregir los 8):
- **1 (Alta, en T12 y T06): volver a la versión anterior del programa.** README, «Volver a una versión anterior del programa». Antes de actualizar se hace una copia completa de la base (archivo de SQLite o `pg_dump -Fc`), y para volver atrás se restaura con el programa anterior. Revertir migraciones no basta: la marca de lección oficial puede quedar en la base. Se comprueba en T12.
- **2 (Media): devolver una lección a su curso daba error 500.** `Lesson.save()` quita la marca a una lección que pasa a otra ruta. `load_courses` repone la oficial, y la lección movida vuelve como lección propia sin chocar.
- **3 (Media): aviso de posición ocupada.** Distingue «otra lección oficial, «…», que se movió ahí» de «una lección propia, «…»». Aclara que el resto del curso sí se cargó.
- **4 (Media): qué es una lección idéntica.** El README explica que se compara el texto sin formato y que `--force` devolvería el formato oficial. La ayuda del comando ya describía la marca.
- **5 (Media): restaurar con la posición máxima.** `restore_lesson` usa el primer número libre cuando el final está en el máximo del campo.
- **7 (Baja): límite de direcciones cruzadas.** Descrito para cualquier dirección que otra ruta ocupe al volver a migrar.
- **8 (Baja): restos en las pruebas.**
  - Ayudante `hub/tests/temp.py`: las carpetas temporales se borran al terminar cada prueba. Antes y después de la suite, el número de carpetas temporales es el mismo (2840).
  - Se quitó `test_codex_review_3.LoadCoursesErrors`, igual a la de `test_course_identity`.
- **Ficha de T05.** Notas en los pasos 4 y 7 (marca de lección oficial y veto). El criterio del `grep` y la prueba del recurso histórico se ajustan al veto.
- El hallazgo 6 (archivos Markdown con firma UTF-8) es de T12.

### Verificación
- SQLite (`CICC_DEMO=1`): `No changes detected` · `Ran 153 tests in 172.560s` · `OK`. PostgreSQL 16.16: `No changes detected` · `Ran 153 tests in 183.342s` · `OK`. `check` sin incidencias en ambos.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `68 files already formatted`.
- **Pruebas nuevas** (`hub/tests/test_codex_review_7.py`, 4). Con el código anterior: `FAILED (failures=3, errors=1)`.

## T12 — Correcciones de la séptima revisión de Codex (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T12-paginas-del-menu`, en `CICC-local\original\T12`. Merge de T05 con las correcciones de T12: `71584a8`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Correcciones de T05.** Llegan con el merge `71584a8`. En `hub/models.py`, `Lesson.save()` junta `clean_lesson()` (T12) con `drop_official_key_when_moved()` (T05).
- **Hallazgo 1 (Alta): volver a la versión anterior del programa.** La guía está en el README, en la sección «Volver a una versión anterior del programa». Se comprobó con una copia de la demo:
  - Con el programa anterior (`30415f2`), la base llega a 0009 y se hace la copia completa.
  - Con el programa nuevo, se ejecuta `migrate`.
  - **Solo revertir** (`migrate hub 0009`) y volver al programa anterior: crear una lección falla (`NOT NULL constraint failed: hub_lesson.official_key`), como encontró Codex.
  - **Restaurar la copia completa** con el programa anterior: la lección se crea, y quedan 26 páginas y todas las lecciones.
- **Hallazgo 6 (Baja): Markdown con firma UTF-8.** `parse_page_file` lee con `utf-8-sig`. El título se reconoce con firma y sin ella (`test_codex_review_7_pages.py`).
- **Hallazgo 8: restos en las pruebas.** `test_section_pages` usa `temp_folder`.
- **`ARQUITECTURA-OBJETIVO.md`.** `SectionPage` y `SectionBlock` están en la tabla de modelos.

### Verificación
- SQLite (`CICC_DEMO=1`): `No changes detected` · `Ran 187 tests in 211.156s` · `OK`. PostgreSQL 16.16: `No changes detected` · `Ran 187 tests in 250.026s` · `OK`. `check` sin incidencias en ambos.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `76 files already formatted`.
- La huella del `demo.sqlite3` de Carlos no cambió (`333f4566e875e09a`).

## T06 — Correcciones de la séptima revisión de Codex (24-11-2026)
- Fecha: 2026-11-24
- Modelo / herramienta: Claude Opus 5.5 (Claude Code)
- Rama y pull request: `tarea/T06-roles-y-permisos`, en `CICC-local\original\T06`. Merge de T12: `13f8da9`. Sin publicar.
- Estado: En revisión

### Qué se corrigió
- **Correcciones de T05 y T12.** Llegan con el merge `13f8da9`:
  - de T05: traslado de lecciones, aviso de posición ocupada, restauración en el máximo, guía para volver a una versión anterior y carpetas temporales de las pruebas;
  - de T12: Markdown con firma UTF-8.
- **Conflictos.** Solo en las importaciones de `test_codex_review_3`, `test_course_identity` y `test_section_pages`. Se conservaron el ayudante `seed_demo` de T06 y `temp_folder` de T05.
- **README (pendiente señalado por Codex).** La fila del Editor dice que agrega, cambia y quita bloques de teoría, y que las páginas del menú no se crean ni se borran.
- **Hallazgo 8, prueba duplicada en T06.** Ya estaba corregido en `58692e0`.
- **Hallazgo 1, volver a una versión anterior.** La guía del README vale también para T06. Antes de actualizar se hace una copia completa de la base, y para volver se restaura con el programa anterior. El procedimiento se comprobó en T12.

### Verificación
- SQLite (`CICC_DEMO=1`): `No changes detected` · `Ran 215 tests in 245.864s` · `OK`. PostgreSQL 16.16: `No changes detected` · `Ran 215 tests in 241.792s` · `OK`. `check` sin incidencias en ambos.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `83 files already formatted`.
## Contenido del área como cursos, con credenciales e imágenes cifradas (fuera del plan)
- Fecha: 2026-11-26
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `contenido-bn`, creada desde `origin/tarea/T06-roles-y-permisos` (incluye T05 y T12). Commit local, sin publicar.
- Estado: En revisión

### Qué se hizo
- `import_docs <manifiesto>` (`hub/services/docs_import.py`) carga una carpeta de documentos Markdown como rutas de aprendizaje, en el orden de un manifiesto JSON. Los documentos y el manifiesto quedan **fuera del repositorio**.
- Las contraseñas detectadas salen del texto y se cifran con Fernet en el modelo `Secret`. La lección guarda la marca `⟦secreto:N⟧`, que el filtro `protect_secrets` muestra como botón. `POST /secreto/<pk>/` la revela solo con `hub.view_secret`, y cada consulta se audita.
- Las imágenes se cifran en el modelo `PrivateAsset` (`private_storage/assets/`) y se sirven solo con sesión por `/privado/<sha256>/`. El saneado admite `img` únicamente con esa fuente.
- La clave `CICC_DATA_KEY` va en `.env` y se genera con `generate_data_key`. `view_secret` se asignó a Editor y Evaluador; Administrador ya recibe todos los permisos.
- Migración `0015_protected_content` (solo crea tablas, es reversible). Guía en `docs/IMPORTAR-DOCUMENTACION.md`.
- Carga local hecha: 11 rutas, 138 lecciones, 796 imágenes cifradas y 31 datos protegidos.

### Desviaciones respecto a la tarea
- Dependencias fuera de la sección 8: `cryptography>=44,<47` (cifrado) y `markdown>=3.7,<4` (tablas y bloques de código de los documentos). Las dos son compatibles con Django 5.2 y Python 3.12/3.13.
- Se agregó `img` a la lista de etiquetas de T05, restringida a `/privado/<sha256>/`. T05 pedía consultarlo con el arquitecto.
- Se cambió `hub/tests/test_roles.py`: Editor y Evaluador reciben `view_secret`. Es un cambio de comportamiento intencional.

### Verificación
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 225 tests in 228.801s` · `OK`.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `92 files already formatted`.
- Manual: ningún valor conocido de contraseña queda en `Lesson.body_html` ni en `Lesson.body`. El adjunto en disco empieza con `gAAAAA` (Fernet), no con la firma PNG. Participante: 🔒 y 403; Editor: botón y 200 con auditoría. Sin sesión, `/privado/` responde 302.
- `git diff` no contiene dominios, IP ni contraseñas de la organización.
- No se ejecutó en PostgreSQL.

### Preguntas para el arquitecto
- ¿Se aprueban las dos dependencias nuevas y la etiqueta `img`?
- ¿El Participante debe ver credenciales de prueba? Hoy no tiene `view_secret`.

### Observaciones
- La detección de claves es por patrones. Las claves sin etiqueta se agregan a la lista `protect` del manifiesto.
- Si se pierde `CICC_DATA_KEY`, las claves y las imágenes cifradas no se pueden recuperar.

## Quitar las evaluaciones de practicantes y reestructurar el repositorio (fuera del plan)
- Fecha: 2026-11-30
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- Se revirtieron las dos entradas anteriores (pruebas de ingreso y de código para practicantes de Control de Calidad): se borraron los dos JSON, `hub/services/assessments.py`, el comando `load_assessments`, su llamada en `seed_demo` y `hub/tests/test_assessments_content.py`. En la base demo local se borraron las dos evaluaciones, sus 20 preguntas y 3 intentos de prueba.
- El repositorio queda en tres carpetas, como pide `memoria/migracion/PLAN-MIGRACION.md` (fase 0):
  - `backend/legacy-django/`: la app Django completa (`config/`, `hub/`, `templates/`, `static/`, `samples/`, `manage.py`, `pyproject.toml`, `requirements*.txt`, `START-DEMO.ps1`, `.env.example`). El proyecto Spring Boot se crea en `backend/`.
  - `frontend/`: vacío, para el proyecto Angular.
  - `memoria/`: todos los `.md`. `docs/arquitecto/` pasó a `memoria/arquitecto/` y los dos `.md` de `hub/content/pages/` a `memoria/contenido/`.
  - En la raíz solo quedan `.github/`, `.gitignore` y `CLAUDE.md`, que ahora apunta a `memoria/AGENTS.md`.
- Los archivos se movieron con `git mv` y conservan su historial.
- `.github/workflows/ci.yml`: `working-directory: backend/legacy-django` para todos los pasos, y la caché de pip apunta a `backend/legacy-django/requirements-dev.txt`.
- Pruebas: `test_config.py` y `test_section_pages.py` leían `.github/`, `README.md` y `_ejemplo.md` desde `BASE_DIR`; ahora los leen desde la raíz del repositorio y desde `memoria/`. Comprueban lo mismo que antes.
- Documentos vigentes con las rutas nuevas: `memoria/AGENTS.md`, `memoria/README.md`, `memoria/IMPORTAR-DOCUMENTACION.md`, `memoria/INSTRUCCIONES-WINDOWS.md` y `memoria/contenido/README.md`. Las entradas anteriores de esta bitácora y los archivos de tareas no se tocaron, porque son registro histórico.
- Nuevo: `memoria/migracion/PLAN-MIGRACION.md`, el plan para pasar a Spring Boot y Angular.

### Verificación (desde `backend/legacy-django/`)
- SQLite (`CICC_DEMO=1`): `System check identified no issues (0 silenced).` · `No changes detected` · `Ran 225 tests in 240.358s` · `OK`. Son 10 pruebas menos que antes por el archivo de pruebas que se quitó.
- `ruff check .` → `All checks passed!` · `ruff format --check .` → `64 files already formatted`.
- No se ejecutó en PostgreSQL ni en la integración continua de GitHub.

### Preguntas para el arquitecto
- La migración reemplaza D1, D12, D14 y D15. Las preguntas están en la sección 6 de `memoria/migracion/PLAN-MIGRACION.md`.

### Observaciones
- El entorno virtual se crea dentro de `backend/legacy-django/`; uno creado en la raíz anterior hay que volver a crearlo.
- `import_docs` sigue leyendo `contenido-bn/` junto al repositorio. Desde la nueva carpeta la ruta es `..\..\..\contenido-bn\manifest.json`.

## Migración, fase 1: proyecto Spring Boot y contexto iam (fuera del plan)
- Fecha: 2026-11-30
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- `backend/`: proyecto Spring Boot 4.1.2 con Java 25 (LTS) y Maven Wrapper, creado desde la plantilla learning-center-platform (DDD, CQRS, `Result`/`ApplicationError`, errores RFC 9457, i18n en/es, Swagger). Paquete `com.cicc.platform`.
- Base de datos: PostgreSQL en `prod` y H2 (modo PostgreSQL) en `dev` y en las pruebas. Flyway crea el esquema (`V1__iam.sql`: `roles`, `users`, `user_roles`) y Hibernate solo lo valida.
- Contexto `iam`:
  - Los cuatro roles (`ROLE_PARTICIPANT`, `ROLE_EDITOR`, `ROLE_EVALUATOR`, `ROLE_ADMIN`) con la misma matriz de `hub/services/roles.py` y los mismos códigos de permiso. Se agregó `manage_users` para el Administrador.
  - El rol y cada permiso son authorities del usuario; los endpoints usan `@PreAuthorize("hasAuthority(...)")`.
  - Login con JWT en `POST /api/v1/tokens`. Usuario inexistente, contraseña incorrecta y cuenta inactiva responden el mismo 401, y el usuario inexistente también compara un hash para no delatarse por el tiempo de respuesta.
  - Sin registro público (D11): `POST /api/v1/users` exige `manage_users`. El primer administrador se crea al arrancar con `CICC_ADMIN_USERNAME` y `CICC_ADMIN_PASSWORD`.
  - `GET /api/v1/users/me` (perfil, roles y permisos, para el menú del frontend) y `PUT /api/v1/users/me/password` (D13).
  - Política de contraseñas igual a la de Django: 8 caracteres o más, no solo dígitos, distinta del usuario.
- Seguro por defecto: en `prod` no hay valores por defecto para la base ni para `JWT_SECRET`, y se rechazan una clave de menos de 32 caracteres y la clave de desarrollo.
- Cambios a la plantilla: el 403 de `@PreAuthorize` ya no cae en el manejador genérico como 500, el 401 sin token responde con el mismo ProblemDetail, CORS se toma de `cicc.cors.allowed-origins`, y se quitaron de OpenAPI los dominios ficticios de la plantilla, sus `.md`, Docker y MySQL.
- Integración continua: job `backend-java` (`./mvnw -B verify` con Temurin 25).
- Documentación: `memoria/BACKEND.md`; estado de las fases en `memoria/migracion/PLAN-MIGRACION.md`.

### Verificación (desde `backend/`, JDK Temurin 25.0.2)
- `mvnw -B package` → `Tests run: 32, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`. Las 32 pruebas son: contexto, matriz de roles (7), validación de commands (7), clave JWT (4) y API con MockMvc sobre H2 (13).
- Manual con el JAR en perfil `dev` (puerto 8081): Flyway `Successfully applied 1 migration ... now at version v1`; `admin` inicia sesión y `/users/me` devuelve `ROLE_ADMIN` con 25 permisos; Swagger UI responde 200; sin token responde 401 en ProblemDetail; con `Accept-Language: es` sale "No se pudo autenticar: Invalid username or password".
- Django: `manage.py test hub.tests.test_config` (lee `ci.yml`) → `Ran 43 tests` · `OK`.
- No se ejecutó contra PostgreSQL ni en la integración continua de GitHub.

### Preguntas para el arquitecto
- Java 25 en lugar del 27 de la plantilla, por ser LTS para el servidor. Ver la pregunta 3 del plan.
- Las de la sección 6 de `memoria/migracion/PLAN-MIGRACION.md`, sobre todo la compatibilidad con las contraseñas de Django.

### Observaciones
- Pendiente de esta fase: bloqueo de login (reemplazo de D14) y el endpoint para activar o desactivar cuentas.
- Un token emitido antes de cambiar la contraseña sigue siendo válido hasta que vence (1 día). Si se desactiva la cuenta, deja de funcionar enseguida, porque cada petición vuelve a leer al usuario.

## Migración, fase 2: contexto learning (fuera del plan)
- Fecha: 2026-11-30
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- `learning` en la API Spring Boot: agregados `LearningPath`, `Lesson` y `Progress`; value objects `Slug` (mismas reglas que `slugify`), `LearningPathId`, `LessonId` y `UserId`; CQRS con command y query services; ACL hacia `iam` para pasar del nombre de usuario a su id.
- `shared`: value object `SafeHtml` con jsoup y la misma lista blanca que `sanitize_html` (D5). Dependencia nueva: `org.jsoup:jsoup` 1.21.2.
- Flyway `V2__learning.sql`: `learning_paths`, `lessons` (posición única por ruta y marca oficial única por ruta, con `NULL` en lugar de `''` porque H2 no tiene índices parciales) y `progress_records` (uno por persona y lección; la lección queda protegida con `RESTRICT`).
- Cursos oficiales: se copiaron `hub/content/courses/` a `backend/src/main/resources/content/courses/`, y se cargan al arrancar con `SeedOfficialCoursesCommand`, que solo crea lo que falta.
- Endpoints y permisos en `memoria/BACKEND.md`.

### Verificación (desde `backend/`, JDK Temurin 25.0.2)
- `mvnw -B test` → `Tests run: 54, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`. Nuevas: `SafeHtmlTest` (6), `SlugTest` (4) y `LearningApiTest` (12): cursos sembrados, siembra idempotente, portada y lección, avance propio y repetido, 403 y 404, slugs oficiales reservados y fijos, posición única y HTML saneado.
- No se ejecutó contra PostgreSQL.

### Observaciones
- Mientras dure la migración, el contenido de los cursos está dos veces: en `legacy-django/hub/content/courses/` y en `backend/src/main/resources/content/courses/`. Un cambio en un curso oficial hay que hacerlo en los dos hasta la fase 6.
- No se portaron `load_courses --force`, `mark_intact_lessons` ni el vínculo de recursos históricos; el último va con el contexto `library`.

## Migración, fase 2: contextos audit y library (fuera del plan)
- Fecha: 2026-11-30
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- `audit`: agregado `AuditRecord`, `AuditContextFacade.record(usuario, acción)` para los demás contextos y `GET /api/v1/audit-records` con `view_audit`. Flyway `V3__audit.sql` con índice por fecha (como `hub_audit_created_idx`).
- `library`: agregados `Resource` y `ResourceVersion`, áreas como enum guardado con su etiqueta, tipos y módulos de `hub/catalog.py`, filtros de `resource_list`, recursos no publicados ocultos, versiones numeradas y descargas registradas en la auditoría. Flyway `V4__library.sql`.
- `shared`: puerto `FileStorageService` con implementación en disco (`CICC_STORAGE_DIR`) que no deja salir de su carpeta.
- `learning`: `LearningContextFacade` para que `library` muestre la ruta que abre un recurso.
- Endpoints y permisos en `memoria/BACKEND.md`.

### Verificación (desde `backend/`, JDK Temurin 25.0.2)
- `mvnw -B test` → `Tests run: 65, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`. Nuevas: `LibraryApiTest` (9: publicados y no publicados, filtros, módulo y ruta vinculada, datos inválidos, 403, versiones con descarga auditada, descarga bloqueada, auditoría con permiso y límite, nombre de archivo con `../`) y `LocalFileStorageServiceTest` (2).
- La primera ejecución encontró un error real: el 404 de la descarga respondía 500, porque el endpoint declara `produces = */*` y Spring no sabía escribir el ProblemDetail. Ahora responde con `application/problem+json`.
- No se ejecutó contra PostgreSQL.

### Observaciones
- `link_legacy_resources` no se portó; la migración de datos trae `learning_path_id`.
- El respaldo JSON y el reporte Excel se harán al final de la fase 2, porque cruzan todos los contextos.

## Migración, fase 2: contexto content (fuera del plan)
- Fecha: 2026-11-30
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- `content`: el menú (`Sections`, con las 26 entradas de `NAV` y los permisos de `GATES`), el agregado `SectionPage` con sus bloques como entidades hijas, siembra de páginas vacías al arrancar y edición con `change_sectionpage`. Flyway `V5__content.sql`.
- `ContentContextFacade.searchTheory`, para la búsqueda global, que solo busca entre las secciones que la persona puede abrir (`search_theory`).
- Endpoints en `memoria/BACKEND.md`.

### Verificación (desde `backend/`, JDK Temurin 25.0.2)
- `mvnw -B test` → `Tests run: 72, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`. Nuevas: `ContentApiTest` (7: orden y número de secciones, menú por rol, página vacía, 403 y 404, edición saneada que reemplaza bloques, 403 y 400 al editar).
- No se ejecutó contra PostgreSQL.

### Observaciones
- `load_pages` (carga desde `hub/content/pages/`) no se portó, porque la carpeta no tiene archivos de teoría. Si se agregan, hace falta portar también el convertidor de Markdown de `hub/services/pages.py`.
- Los permisos `auth.*` de Django pasan a `manage_users`.

## Migración, fase 2: contexto assessment (fuera del plan)
- Fecha: 2026-11-30
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- `assessment`: agregados `Assessment`, `Question` y `Attempt`, y value object `QuestionSnapshot`. Incluye lo que pedía T07 y que Django no tenía: copia de preguntas en el intento (D8), un solo intento abierto garantizado por la base (D9), `max_attempts`, cierre de vencidos con tarea programada y al consultar, y examen sin respuestas correctas ni explicaciones.
- Excel con Apache POI (`org.apache.poi:poi-ooxml` 5.4.1, dependencia nueva): plantilla, importación todo o nada con los límites de Django y los de T07 (20 MB descomprimidos, 200 partes), y reporte con fórmulas escapadas.
- Auditoría de inicio y fin de evaluación, importación y exportación, con los mismos textos que Django.
- `shared`: el manejador global responde 400 a JSON inválido, a un parámetro o archivo que falta y a un id que no es número.
- Flyway `V6__assessment.sql`. Endpoints en `memoria/BACKEND.md`.

### Verificación (desde `backend/`, JDK Temurin 25.0.2)
- `mvnw -B test` → `Tests run: 96, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`. Después se agregó `ConcurrentStartTest` (8 hilos inician a la vez y obtienen el mismo intento), que pasa sola: `Tests run: 1, Failures: 0`.
- Nuevas: `AttemptTest` (7), `AssessmentApiTest` (10: recorrido completo con auditoría, examen sin respuestas, banco editado sin cambiar intentos abiertos ni cerrados, respuestas inválidas, intento ajeno, límite de intentos, vencidos, evaluación sin preguntas, permisos y validación, id no numérico), `SpreadsheetApiTest` (7: plantilla, importación auditada, todo o nada, encabezados y archivo inválido, archivo que se descomprime de más, 403, reporte con fórmula escapada) y `ConcurrentStartTest` (1).
- No se ejecutó contra PostgreSQL.

### Observaciones
- La nota se redondea a un decimal con redondeo hacia arriba (`Math.round`). Python usa redondeo bancario sobre el valor binario, así que en algún caso límite la nota puede diferir en 0,1.
- La migración de datos (fase 5) tiene que llenar `snapshot` de los intentos de Django con las preguntas actuales de su evaluación, como pedía T07.

## Migración, fase 2: contexto vault (fuera del plan)
- Fecha: 2026-11-30
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- `vault`: agregados `Secret` y `PrivateAsset`, revelación de datos protegidos con `view_secret` y auditoría (mismo texto que Django), e imágenes cifradas servidas a usuarios autenticados.
- Fernet implementado con el JDK (AES-128-CBC y HMAC-SHA256), compatible con `cryptography.fernet`: los datos cifrados por Django se leen con la misma `CICC_DATA_KEY`. Huella HMAC igual a `fingerprint()`. Sin dependencias nuevas.
- Flyway `V7__vault.sql`. El token Fernet se guarda como texto, porque es base64; en Django estaba en un `BinaryField`.

### Verificación (desde `backend/`, JDK Temurin 25.0.2)
- `mvnw -B test` → `Tests run: 109, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`.
- `FernetDataCipherTest` (7): descifra el token del vector oficial de la especificación de Fernet y, con la misma marca de tiempo y el mismo IV, cifra exactamente ese token; rechaza un token alterado, otra clave, la clave vacía o mal formada.
- `VaultApiTest` (5): revelación con auditoría y `no-store`, valor repetido guardado una vez, 403 y 404, imagen cifrada en disco y servida descifrada, 404 y 401.
- No se ejecutó contra PostgreSQL ni con datos cifrados reales de Django.

### Observaciones
- `import_docs` y `generate_data_key` siguen en Django. Si se portan, `VaultService.protect` y `storeAsset` ya hacen la parte de cifrado.
- Una imagen dentro del HTML no puede mandar el token JWT. El frontend debe descargarla con el token y mostrarla como `blob:` (anotado en `memoria/BACKEND.md`).

## Migración, fase 2: búsqueda global, dashboard y respaldo (fuera del plan)
- Fecha: 2026-11-30
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- `overview`: búsqueda global y dashboard con las mismas reglas de Django, armados con facades nuevos de `library` y `learning` y con los de `content` y `assessment`.
- Respaldo JSON (`export_backup`, auditado): las 11 tablas de `BACKUP_MODELS` en el mismo orden, con las personas por nombre de usuario y sin contraseñas ni datos protegidos.
- Con esto la fase 2 queda en revisión: los seis contextos del plan (`library`, `learning`, `content`, `assessment`, `vault` y `audit`) tienen API y pruebas.

### Verificación (desde `backend/`, JDK Temurin 25.0.2)
- `mvnw -B verify` → `Tests run: 113, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`. Nuevas: `OverviewApiTest` (2) y `BackupApiTest` (2).
- La primera corrida de `BackupApiTest` falló por un error de la prueba, no del respaldo: buscaba el texto `"users"` en todo el JSON, y la página de la sección `users` lo contiene. La prueba ya comprueba la lista exacta de tablas.
- No se ejecutó contra PostgreSQL ni en la integración continua de GitHub.

### Observaciones
- Lo que queda pendiente del backend está al final de `memoria/BACKEND.md`.

## Migración, fase 3: proyecto Angular y sistema de diseño (fuera del plan)
- Fecha: 2026-11-30
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- `frontend/`: Angular 22 con Angular Material y ngx-translate, con el estilo del repositorio learning-center (bounded contexts, entidades, assemblers, api y stores con signals). Se quitó `json-server`: se usa la API real con `proxy.conf.json`.
- Contextos `iam` (login, token, interceptor y guardia), `content` (menú y teoría de las secciones) y `overview` (dashboard).
- Sistema de diseño nuevo: cian y verde, tema claro y oscuro, menú lateral agrupado que se colapsa y pasa a panel en móvil, sin fuentes ni iconos externos. Detalle en `memoria/FRONTEND.md`.

### Verificación
- `ng build` (producción) → `Initial total 324.09 kB` (86.95 kB comprimido), sin advertencias después de subir a 6 kB el aviso de CSS por componente (el layout tenía 4.06 kB).
- Con la API en `dev` y `ng serve`, recorrido en Chrome sin ventana (puppeteer-core): sin sesión `/dashboard` redirige a `/sign-in?returnUrl=%2Fdashboard`; con contraseña incorrecta se muestra «Usuario o contraseña incorrectos.»; con `admin` entra al dashboard con 26 secciones en el menú; `/glossary` muestra su teoría con el título «CICC · Glosario»; se probaron tema claro, oscuro y pantalla de 390 px. Único error de consola: el 401 de la contraseña incorrecta, que es el esperado.
- Las primeras capturas mostraron el `primary-container` cian casi neón en tema claro. Se cambió por superficies con el primario mezclado al 12 % y un degradado de marca fijo.

### Preguntas para el arquitecto
- El plan pedía aprobar el sistema de diseño con Carlos antes de programar las vistas (sección 4). Las decisiones están en `memoria/FRONTEND.md`.

## Migración, fase 1: bloqueo de inicio de sesión y activación de cuentas (fuera del plan)
- Fecha: 2026-12-02
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- Bloqueo de inicio de sesión en la API, en reemplazo de `django-axes` (D14): 5 fallos por usuario y dirección bloquean 15 minutos, aun con la contraseña correcta; un inicio correcto reinicia el contador. Agregado `LoginFailure` en `iam`, tabla `login_failures` (Flyway V8, reversible con `DROP TABLE`) y respuesta 429 (`TOO_MANY_REQUESTS`) con los minutos que faltan, en inglés y español.
- `PUT /api/v1/users/{id}/activation` (`manage_users`): activa o desactiva una cuenta. Reactivar levanta el bloqueo. Un administrador no puede desactivarse a sí mismo (422).
- Auditoría de acceso, como pedía T08: inicio correcto, intento fallido, bloqueo, cambio de contraseña y activación o desactivación de cuentas. Del intento fallido solo se guarda el usuario escrito, recortado.
- `Clock` como bean en `shared` para leer la hora en los servicios.

### Verificación (desde `backend/`, JDK Temurin 25.0.2)
- `mvnw -o verify` → `Tests run: 126, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`. Nuevas: `LoginFailureTest` (4) y `AccountSecurityApiTest` (9). El vencimiento del bloqueo se prueba moviendo `locked_until` en la base, sin esperar.
- No se ejecutó contra PostgreSQL ni en la integración continua de GitHub.

### Observaciones
- El login de Angular muestra hoy «Usuario o contraseña incorrectos.» para cualquier error. Cuando se retome el frontend, debe mostrar el mensaje del 429 (el campo `detail` ya viene traducido).
- En `prod`, `server.forward-headers-strategy=framework` hace que la dirección salga de `X-Forwarded-For`. Solo es seguro detrás del proxy de T09; anotado en `BACKEND.md`.

## Migración: importación de la documentación y restauración del respaldo en la API (fuera del plan)
- Fecha: 2026-12-02
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- `import_docs` portado a la API, en el contexto `learning`: manifiesto, orden de los archivos, claves cifradas con `⟦secreto:N⟧`, imágenes cifradas en `/privado/<sha256>/`, `--update` y todo o nada. Se ejecuta al arrancar con `--cicc.import.manifest`. Dependencia nueva: `org.commonmark:commonmark` y `commonmark-ext-gfm-tables` 0.24.0, en lugar de `markdown` de Python.
- `POST /api/v1/backups/restorations`: restaura el respaldo JSON en una instalación nueva, con las reglas de `BACKEND.md`.
- `VaultService`: `protectTracked` y `storeAssetTracked`, que dicen si el dato o la imagen son nuevos.

### Verificación (desde `backend/`, JDK Temurin 25.0.2)
- `mvnw -o verify` → `Tests run: 140, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`. Nuevas: `CommonMarkDocumentConverterTest` (7), `DocsImportTest` (5) y `BackupRestoreApiTest` (2, en su propia base H2).
- Importación real del contenido BN en la base de desarrollo: 11 rutas, 138 lecciones, 31 datos protegidos y 796 imágenes, sin imágenes faltantes. Son los mismos conteos de la base demo de Django.
- Con la API levantada se revisó por HTTP: 14 rutas en el catálogo (3 oficiales y 11 BN), 1 081 imágenes referenciadas en las lecciones BN, 66 marcas de secreto, ningún valor de `protect` en claro, y `GET /api/v1/private-assets/{sha}` devuelve el PNG descifrado.
- No se ejecutó contra PostgreSQL ni en la integración continua de GitHub.

### Observaciones
- El frontend todavía no reemplaza `/privado/<sha256>/` por un `blob:` descargado con el token, ni muestra `⟦secreto:N⟧` como botón. Sin eso, las imágenes y las claves de las lecciones importadas no se ven en Angular.
- La nueva dependencia commonmark requiere la aprobación de Carlos (pregunta 4 del plan).

### Preguntas para el arquitecto
- La restauración reemplaza el contenido y se niega si hay avance o intentos. ¿Basta para el uso previsto (instalación nueva) o se quiere también fusionar con una base en uso?

## Migración: menú, pendientes del backend y migración de datos (fuera del plan)
- Fecha: 2026-12-02
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- Menú: la navegación trae `group` y `parent`. «Conocimiento del área», sus temas y «Mapa de componentes» cuelgan de «Biblioteca» (pedido de Rafael). El frontend los dibuja debajo de Biblioteca y los pliega.
- Mover una lección a otra ruta (`PUT /api/v1/lessons/{id}/learning-path`), con su avance. Las oficiales no se mueven.
- `load_pages` en la API (archivos en `content/pages/`, Flyway V9 con `source_hash`) y `--cicc.generate-data-key=true`.
- Fase 5: `manage.py export_migration` en Django y `--cicc.migrate.bundle` en la API. La API acepta el hash de Django y lo pasa a BCrypt en el primer inicio de sesión.
- Corregido: la restauración del respaldo fallaba cuando un recurso abría una ruta (orden de inserción).
- Integración continua: job `backend-java-postgres`, con la suite de la API sobre PostgreSQL 16.

### Verificación
- API: `mvnw -o verify` → `Tests run: 149, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`.
- Django, con `CICC_DEMO=1`: `manage.py check` → `System check identified no issues (0 silenced).`; `makemigrations --check --dry-run` → `No changes detected`; `manage.py test hub` → `Ran 228 tests` · `OK`; `ruff check .` → `All checks passed!`; `ruff format --check .` → `67 files already formatted`.
- Frontend: `ng build` sin errores (`Initial total 324.53 kB`).
- Ensayo de la fase 5 con la base demo: 14 de 14 conteos iguales; inicio de sesión con contraseña de Django, imágenes y claves comprobados (ver `migracion/MIGRACION-DE-DATOS.md`).
- PostgreSQL 17.6 local, con tres bases de prueba vacías: `mvnw -o verify` → `Tests run: 149, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`; Flyway aplicó V1 a V9, y la restauración y la migración corrieron en sus propias bases de PostgreSQL. El job de GitHub todavía no se ha ejecutado.

### Preguntas para el arquitecto
- Contraseñas (pregunta 2 del plan): la API acepta el hash de Django. ¿Se mantiene así o cada persona restablece la suya?
- Reubicar «Conocimiento del área» dentro de Biblioteca cambia el mapa de pantallas de `DISEÑO.md`. ¿Lo apruebas?

## Migración: temas de la biblioteca como cursos y suite sobre PostgreSQL (fuera del plan)
- Fecha: 2026-12-02
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- Rafael decidió que cada tema del conocimiento del área, dentro de Biblioteca, sea como un curso con los cursos del área que le corresponden, con lecciones y avance. Flyway V10 agrega `learning_paths.topic`; `PUT /api/v1/learning-paths/{id}/topic`, `GET /api/v1/learning-paths?topic=` y `GET /api/v1/knowledge-topics`. El manifiesto acepta `topic` por curso y los cursos oficiales lo traen en `course.json`.
- En la base de desarrollo: 11 temas asignados a los cursos BN sin tocar sus 138 lecciones (ver `BACKEND.md`).
- La suite se corrió sobre el PostgreSQL 17 local, incluidas la restauración y la migración en bases propias (`CICC_TEST_RESTORE_DB_URL`, `CICC_TEST_MIGRATION_DB_URL`); el job de GitHub crea esas bases.

### Verificación (desde `backend/`, JDK Temurin 25.0.2)
- H2: `mvnw -o verify` → `Tests run: 152, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`. Nuevas: `KnowledgeTopicsApiTest` (2) y un caso de `DocsImportTest`.
- PostgreSQL 17.6 con tres bases vacías: `Tests run: 152, Failures: 0, Errors: 0, Skipped: 0` · `BUILD SUCCESS`, con V1 a V10. Las bases de prueba se borraron al terminar.
- `GET /api/v1/knowledge-topics` con un participante: los 10 temas en orden, Mainframe con 5 cursos y 67 lecciones.

### Preguntas para el arquitecto
- La agrupación por temas sale de la decisión de Rafael de poner el conocimiento del área dentro de Biblioteca. Está pendiente de tu aprobación junto con esa reubicación.
  - **Respuesta (2-12-2026, según Rafael):** Carlos aprobó mover el conocimiento del área dentro de Biblioteca, con cada tema como un curso.

## Migración, fase 4: tareas del frontend para el agente (fuera del plan)
- Fecha: 2026-12-02
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael
- Rama y pull request: `rafael`. Sin pull request.
- Estado: Pendiente (las pantallas las programa GitHub Copilot)

### Qué se hizo
- `memoria/migracion/FASE4-FRONTEND.md`: doce tareas en orden (F4-01 a F4-12), con los endpoints, los campos que devuelve cada uno, los permisos, los criterios de terminado y la verificación. Primero van las imágenes cifradas y las claves, porque todas las pantallas de contenido las usan.
- No se cambió código.

## Migración, fase 4: F4-02, F4-03 y F4-04 (fuera del plan)
- Fecha: 2026-12-02
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael. F4-01 y F4-01b las hizo GitHub Copilot.
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- F4-02: el 429 del login muestra «Vuelve a intentarlo en N minutos» y deshabilita «Entrar» hasta que pase el bloqueo.
- F4-03 y F4-04: contexto `learning/` con el catálogo de rutas, la portada y la lección; completar una lección actualiza la lección, la ruta y el catálogo sin recargar.
- Encontrado al probar en el navegador y corregido en `app-rich-content` y `styles.css`:
  - los enlaces del índice de los documentos (`#ancla`) sacaban de la lección hacia `/dashboard#…`;
  - los enlaces largos y el buscador de la cabecera desbordaban la página a 390 px.
- Las tarjetas de rutas del dashboard abren su ruta.

### Verificación
- `ng build` sin errores ni advertencias (`Initial total 325.79 kB`). `ng test`: `Test Files 3 passed`, `Tests 13 passed`; nuevas: `learning.store.spec.ts` (4), `iam-api.spec.ts` (3) y la del ancla en `rich-content.spec.ts`.
- Recorrido con Chrome sin ventana (Playwright) contra la API de desarrollo:
  - catálogo con 14 rutas en 3 áreas; la búsqueda «cobol» deja 1 y el filtro Distribuido deja 3;
  - la lección 1 de `bn-03` carga sus 107 imágenes, sin ninguna que se salga, también a 390 px;
  - con `admin` la clave se revela y aparece «Copiar»; con `alumno` el botón dice «Sin permiso» y está deshabilitado;
  - completar sube la ruta de 0 % a 50 %;
  - 5 fallos de login muestran el bloqueo de 15 minutos;
  - sin desborde a 390 px en tema claro ni oscuro, y sin errores en la consola.
- Quedó en la base de desarrollo: `alumno` tiene completada la lección 1 de `bn-03-inicio-de-dia`.

## Migración, fase 4: F4-10, F4-11 y F4-12, cierre del frontend (fuera del plan)
- Fecha: 2026-12-03
- Modelo / herramienta: Claude Opus 5.5 (Claude Code), a pedido de Rafael. F4-05 a F4-09 (con F4-06b) las hizo GitHub Copilot en VS Code y las revisó Claude; Copilot no dejó entradas aquí.
- Rama y pull request: `rafael`. Sin pull request.
- Estado: En revisión

### Qué se hizo
- F4-10 (`assessment/`): banco de preguntas `/questions` con filtro por evaluación, alta, edición, plantilla e importación de Excel; crear y editar evaluaciones en `/assessments`; `/reports` con cifras, barras en CSS (mejor puntaje y nota aprobatoria) y «Exportar intentos».
- F4-11: `/users` (alta con la política de contraseñas a la vista, activar y desactivar; 409 y 422 explicados), `/roles` de solo lectura, contexto nuevo `audit/` con `/audit` en hora de Lima (100, 250 o 500), `/backups` con descarga y restauración tras un diálogo de confirmación, «Cambiar mi contraseña» en el menú del usuario y editor de teoría (título, introducción y bloques que se agregan, quitan y reordenan) en `/settings` y en los temas.
- F4-12: `section-pending` solo queda para `/settings`, con el aviso de que la configuración se hace en el servidor. `FRONTEND.md` con las pantallas, los contextos y las descargas; fase 4 «En revisión» en el plan.
- Comunes: `permissionGuard` en las rutas de evaluador y administración (`/forbidden` con «No tienes permiso para esta sección»), `saveBlob()` y lectura del `detail` de un blob, `ConfirmDialog`, y `SessionCleanup`, que vacía todos los stores al cerrar sesión, cuando vence el token y cuando entra otra cuenta en la misma pestaña.

### Desviaciones respecto a la tarea
- `/questions` usa `change_question`, como el menú. Las pantallas de administración, además de ocultar los botones, quedan cerradas por la guardia: con solo ocultarlos, una persona sin permiso que escribía la dirección veía la pantalla y un 403.
- Se corrigieron dos errores de F4-07 y F4-08 que la revisión no había visto: `learning.library` estaba dos veces en `es.json` y `en.json` (el navegador se quedaba con la segunda), y los textos `library.*` de recursos estaban dentro de `learning`, así que la videoteca y los enlaces mostraban las claves.

### Verificación
- `ng build` sin errores ni advertencias (`Initial total 398.52 kB`). `ng test`: `Test Files 10 passed`, `Tests 45 passed`; nuevas: `evaluator.store.spec.ts` (7), `accounts.store.spec.ts` (6) y `audit.store.spec.ts` (2).
- Todas las claves de traducción que usa el código existen en español e inglés (script que cruza `.ts`/`.html` con los dos JSON: 422 claves).
- Recorrido con Chrome sin ventana (Playwright) contra la API de desarrollo, con `admin` a 1280 px en tema claro y a 390 px en tema oscuro: `/questions`, `/reports`, `/assessments`, `/users`, `/roles`, `/audit`, `/backups`, `/settings`, `/mainframe` y `/library` cargan; se abren los diálogos de nueva evaluación, editor de teoría y cambio de contraseña; sin errores en la consola. Al salir y entrar con `alumno` en la misma pestaña, el menú se vuelve a pedir y `/users` muestra «No tienes permiso».
- No se crearon ni cambiaron datos en la base de desarrollo. La base no tiene evaluaciones, así que el formulario de preguntas y el examen no se probaron con datos reales (sí con pruebas unitarias).

### Preguntas para el arquitecto
- Ninguna.

### Observaciones
- Las tablas de `/users` y `/audit` se deslizan de lado a 390 px.
