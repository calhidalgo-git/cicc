# CICC: plan de migración a Spring Boot y Angular

Propuesto por: Rafael. Fecha: 30 de noviembre de 2026. Estado: **pendiente de aprobación de Carlos**.

## 1. Qué cambia

Hoy CICC es un monolito Django con plantillas de servidor. Pasa a tener dos piezas:

- **backend/**: una API REST en Java con Spring Boot y DDD por bounded contexts.
- **frontend/**: una SPA en Angular con un diseño renovado, más fresco que el actual.

Además, toda la documentación del proyecto (los `.md`) vive en **memoria/**.

Esto reemplaza decisiones de `arquitecto/ARQUITECTURA-OBJETIVO.md`:

| Decisión actual | Qué pasa |
|---|---|
| Sección 1: "No es meta cambiar de framework ni rediseñar la interfaz" | Se reemplaza: la meta ahora es justamente esa |
| Principio 1: "Evolucionar, no reescribir" | Se reemplaza por una migración por fases con la app Django funcionando hasta el corte |
| D1: monolito Django, sin API REST ni framework de frontend | Se reemplaza por API REST (Spring Boot) + SPA (Angular) |
| D12: Waitress + WhiteNoise | Se reemplaza por un JAR de Spring Boot y el build estático de Angular |
| D14: `django-axes` | Se reemplaza por un bloqueo equivalente en Spring Security (5 fallos, 15 minutos) |
| D15: `ruff` | Aplica solo al código Django mientras exista |

Se mantienen tal cual: D3 (PostgreSQL en servidor), D5 (HTML saneado), D6 (nada depende de títulos), D8 (el intento guarda copia de sus preguntas), D9 (un intento abierto por persona y evaluación), D10 y D11 (permisos y roles), D13 (sin correo), el principio 2 (los datos de las personas no se pierden) y el principio 6 (cada cambio se prueba).

## 2. Estructura del repositorio

```
backend/
  legacy-django/      la app Django actual, funcionando, como referencia (se borra en la fase 6)
  (proyecto Spring Boot, se crea en la fase 1)
frontend/
  (proyecto Angular, se crea en la fase 3)
memoria/
  AGENTS.md, README.md, ARQUITECTURA.md, DISEÑO.md, ...
  arquitecto/         plan, arquitectura objetivo, bitácora y tareas T01 a T12
  contenido/          formato de los archivos de contenido de páginas
  migracion/          este plan
```

En la raíz solo quedan `.github/`, `.gitignore` y un `CLAUDE.md` de una línea que apunta a `memoria/AGENTS.md`, porque Claude Code solo lee ese archivo desde la raíz.

## 3. Backend: Spring Boot

**Base:** Spring Boot 4, Java 25, Maven (wrapper incluido), Spring Data JPA, Spring Security con JWT, PostgreSQL en servidor y H2 en demo y pruebas, Flyway para migraciones, springdoc (Swagger), i18n en español e inglés y errores en formato RFC 9457.

**Estilo:** DDD como en learning-center-platform. Cada bounded context tiene `domain` (agregados, value objects, commands, queries), `application` (command services y query services separados, CQRS), `infrastructure` (persistencia) e `interfaces` (REST: resources, assemblers y controllers). Los errores de negocio viajan con el patrón `Result`.

**Bounded contexts** (salen de los modelos de `hub/models.py`):

| Contexto | Agregados | Hoy en Django |
|---|---|---|
| `iam` | User, Role | `auth`, `hub/services/roles.py`, login |
| `library` | Resource, ResourceVersion | biblioteca, recursos, descargas |
| `learning` | LearningPath, Lesson, Progress | rutas, lecciones, progreso, `load_courses` |
| `assessment` | Assessment, Question, Attempt | evaluaciones, examen, resultados, importación Excel |
| `content` | SectionPage, SectionBlock | páginas del menú, `load_pages` |
| `vault` | Secret, PrivateAsset | credenciales e imágenes cifradas, `import_docs` |
| `audit` | Audit | auditoría, reportes, respaldo |

**Datos:** Flyway crea un esquema equivalente al de Django. Un script de migración copia los datos de la base Django (usuarios, progreso, intentos, auditoría, contenido) a la nueva. Las contraseñas no se pueden copiar porque Django y Spring usan formatos de hash distintos: o se acepta el formato `pbkdf2_sha256` de Django con un `PasswordEncoder` propio, o cada persona restablece la suya. **Lo decide Carlos.**

## 4. Frontend: Angular

**Base:** Angular (versión estable actual), Angular Material, signals para el estado, ngx-translate (es/en), y `HttpClient` hacia la API.

**Estilo:** como el repo learning-center, por bounded context con `domain`, `infrastructure` (api, endpoints, assemblers, resources), `application` (stores con signals) y `presentation` (componentes y vistas).

**Diseño nuevo:** se conserva el mapa de pantallas de `DISEÑO.md` (las mismas secciones del menú y los mismos flujos), pero con un estilo nuevo:

- paleta más clara y fresca, con un color de acento y modo oscuro;
- tipografía más grande y con más aire, tarjetas con esquinas redondeadas y sombras suaves;
- menú lateral que se colapsa, cabecera limpia y estados vacíos con ilustración;
- examen a pantalla limpia con temporizador visible y barra de progreso;
- adaptable a pantallas chicas.

Antes de programar las vistas se arma un sistema de diseño (colores, tipografía, espaciado, componentes base) y se aprueba con Carlos.

## 5. Fases

Cada fase es una o varias tareas con su propio archivo en `memoria/arquitecto/tareas/`, su entrada en la bitácora y sus pruebas, igual que T01 a T12.

| Fase | Qué se hace | Terminada cuando | Estado |
|---|---|---|---|
| 0 | Reestructurar el repositorio en las tres carpetas y ajustar la integración continua | La app Django arranca y pasa sus pruebas desde `backend/legacy-django/` | Hecha (30-11-2026) |
| 1 | Crear el proyecto Spring Boot, el contexto `iam` (login JWT, roles y permisos) y el esquema con Flyway | Login y permisos con pruebas; Swagger publicado | En revisión (30-11-2026), ver `BACKEND.md` |
| 2 | Migrar los contextos `library`, `learning`, `content`, `assessment`, `vault` y `audit`, uno por tarea | Cada endpoint tiene pruebas y cubre lo que hacía la vista Django | En revisión (30-11-2026), ver `BACKEND.md` |
| 3 | Crear el proyecto Angular y el sistema de diseño nuevo | Login, menú y dashboard funcionando contra la API | En revisión (30-11-2026), ver `FRONTEND.md` |
| 4 | Migrar las pantallas, una sección por tarea | Cada pantalla de `DISEÑO.md` existe en Angular | En revisión: tareas F4-01 a F4-12 de `FASE4-FRONTEND.md` hechas (3-12-2026) |
| 5 | Script de migración de datos y ensayo con una copia de la base | Mismos conteos de usuarios, progreso, intentos y auditoría en ambas bases | En revisión (2-12-2026): ensayo con la base demo, 14 de 14 conteos iguales, ver `MIGRACION-DE-DATOS.md` |
| 6 | Corte: despliegue nuevo, borrar `backend/legacy-django/` y poner al día la documentación | La app nueva reemplaza a la anterior en el servidor interno | Pendiente |

### Pendiente de la fase 1

- **Bloqueo de login (reemplazo de D14):** hecho el 2-12-2026. 5 fallos por usuario e IP bloquean 15 minutos (ver `BACKEND.md`).
- **Contraseñas de Django:** la API ya acepta el hash de Django y lo pasa a BCrypt al entrar (2-12-2026). Si Carlos elige que cada persona la restablezca (pregunta 2), solo cambia la migración.
- **Activar y desactivar cuentas:** hecho el 2-12-2026 con `PUT /api/v1/users/{id}/activation`.

## 6. Preguntas para Carlos

1. ¿Apruebas reemplazar D1, D12, D14 y D15 (sección 1)?
2. Contraseñas: ¿se acepta el hash de Django en Spring o cada persona la restablece?
3. ¿El servidor interno tiene Java 25? Si no, ¿qué versión de Java está permitida?
4. ¿Las nuevas dependencias (Spring Boot, Flyway, springdoc, Angular Material, ngx-translate) quedan aprobadas en bloque o una por una?
5. ¿La app Django sigue en producción hasta la fase 6 o se congela desde ya?
