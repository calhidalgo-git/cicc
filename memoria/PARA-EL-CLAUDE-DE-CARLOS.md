# Contexto para el Claude de Carlos

Para: el modelo que trabaje con Carlos en este repositorio. Fecha: 3-12-2026. Lo escribió el Claude de Rafael.

Carlos es el arquitecto y quien aprueba. Lo que sigue es el estado real de la rama `rafael` para que lo pongas al día sin releer los 93 commits. Si algo de aquí choca con el código o con `BITACORA.md`, manda el código y después la bitácora.

## Estado en una tabla

| Pieza | Dónde | Estado |
|---|---|---|
| App Django (referencia) | `backend/legacy-django/` | Funciona; 228 pruebas OK. Se borra en la fase 6 |
| API Spring Boot 4.1.2 / Java 25 | `backend/` (paquete `com.cicc.platform`) | Completa; 152 pruebas OK en H2 y en PostgreSQL 17.6 local |
| SPA Angular 22 | `frontend/` | Todas las pantallas del menú; build limpio y 45 pruebas OK |
| Migración de datos | `export_migration` (Django) → `--cicc.migrate.bundle` (API) | Ensayada con la base demo: 14 de 14 conteos iguales |
| Fases del plan | `memoria/migracion/PLAN-MIGRACION.md` | Fase 0 hecha; fases 1 a 5 «En revisión»; fase 6 (corte) pendiente |
| Tareas T01 a T12 | `memoria/arquitecto/PLAN.md` | T01 a T04 hechas (en `main`); T05, T06 y T12 «En revisión»; T07 a T11 «Pendiente» |

`main` llega hasta T04. Todo lo demás está solo en `rafael`, sin pull request: Rafael lo abre a mano cuando Carlos diga cómo.

## Qué leer, en este orden

1. `memoria/AVANCES-RAFAEL.md`: el resumen para Carlos, con sus preguntas abiertas (sección 2).
2. `memoria/migracion/PLAN-MIGRACION.md`: el plan, las fases y la sección 6, con las preguntas para Carlos.
3. `memoria/BACKEND.md`: cada endpoint con su permiso, las variables de entorno y los pendientes.
4. `memoria/FRONTEND.md`: la arquitectura del front, la sesión, el sistema de diseño y la tabla de pantallas con sus permisos.
5. `memoria/migracion/MIGRACION-DE-DATOS.md`: el procedimiento del corte.
6. `memoria/arquitecto/BITACORA.md`, desde «Quitar las evaluaciones de practicantes y reestructurar el repositorio». Cada entrada de la migración trae la salida real de las pruebas.

## Arquitectura

### API (`backend/`)

- **Estilo:** learning-center-platform. Cada bounded context tiene:
  - `domain`: agregados, value objects, commands y queries;
  - `application`: command services y query services separados;
  - `infrastructure`: persistencia JPA;
  - `interfaces`: REST con resources, assemblers y controllers.
- **Errores de negocio:** viajan con `Result` / `ApplicationError` y salen como RFC 9457, traducidos según `Accept-Language` (es/en).
- **Contextos:** `iam`, `learning`, `library`, `content`, `assessment`, `vault`, `audit` y `overview` (búsqueda, dashboard, respaldo y restauración). Se comunican por facades (`*ContextFacade`).
- **Esquema:** Flyway de V1 a V10 en `src/main/resources/db/migration`. Hibernate solo valida.
- **Perfiles:** `dev` y las pruebas usan H2 en modo PostgreSQL (la base de desarrollo está en `backend/data/`). `prod` usa PostgreSQL y no tiene valores por defecto.
- **Seguridad:**
  - JWT en `POST /api/v1/tokens`.
  - El rol y cada permiso son authorities, y los endpoints los piden con `@PreAuthorize("hasAuthority('<permiso>')")`.
  - Bloqueo de 5 fallos durante 15 minutos (tabla `login_failures`, responde 429).
  - Se acepta el hash `pbkdf2_sha256` de Django y se pasa a BCrypt al iniciar sesión.
- **Cifrado (`vault`):** Fernet implementado con el JDK, compatible con `cryptography.fernet`, con la misma `CICC_DATA_KEY` de `backend/legacy-django/.env`.

### Frontend (`frontend/`)

- **Estilo:** learning-center, por bounded context:
  - `domain/model`: entidades con campos `#` y get/set;
  - `infrastructure`: `*-response.ts`, `*-assembler.ts` y `*-api.ts`;
  - `application`: stores con signals, `providedIn: 'root'`;
  - `presentation`: `*.routes.ts` y `views/`.
- **Contextos:** `iam`, `content`, `overview`, `learning`, `library`, `assessment`, `audit`, `search` y `shared`.
- **Componentes:** standalone, con `inject()` y `@if` / `@for`. Usa Angular Material y ngx-translate (`public/i18n/es.json` y `en.json`). No usa fuentes ni iconos externos.
- **Rutas de la API:** van en `src/environments/environment.ts` **y** en `environment.development.ts`.
- **Sesión:**
  - `bearer-token.interceptor.ts` pone el token. Ante un 401 limpia la sesión; usa `Injector` de forma diferida para evitar DI circular.
  - `permissionGuard(permiso)` manda a `/forbidden`.
  - `shared/application/session-cleanup.ts` vacía todos los stores cuando cambia el usuario.
- **Contenido protegido:** las imágenes `/privado/<sha256>/` se descargan con el token y se muestran como `blob:`, y `⟦secreto:N⟧` se muestra como botón. Lo hace `app-rich-content` (F4-01).
- **Descargas:** pasan por `shared/infrastructure/file-download.ts`, con `saveBlob` y el `detail` leído de un blob de error.

## Cómo arrancar y verificar (Windows, PowerShell)

```powershell
# API, desde backend/
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\temurin-25.0.2"
$env:CICC_DATA_KEY = '<de backend\legacy-django\.env>'
.\mvnw.cmd spring-boot:run          # :8080, Swagger en /swagger-ui/index.html
.\mvnw.cmd -o verify                # 152 pruebas

# Front, desde frontend/
npm start                           # :4200 con proxy.conf.json; sin el proxy el login falla
npx ng build                        # sin errores ni advertencias
npx ng test --watch=false           # 45 pruebas

# Django, desde backend/legacy-django/ con CICC_DEMO=1
python manage.py test hub           # 228 pruebas
ruff check . ; ruff format --check .
```

Cuentas de desarrollo: `admin` / `DemoQA!2026` y `alumno` / `Alumno2026!`.

## Reglas que siguen vigentes

- `memoria/AGENTS.md` manda: no cambiar decisiones de la arquitectura objetivo sin Carlos, no inventar, no debilitar pruebas, interfaz y documentación en español, identificadores en inglés y nada de datos reales de la organización en el repositorio.
- **Nunca subir** `.env`, `demo.sqlite3`, `private_storage/` ni el manifiesto ni los documentos del área (`../contenido-bn/`). Están fuera del repositorio a propósito.
- **Commits sin trailers `Co-authored-by`.** Es una regla de Rafael para este repositorio.
- No hacer `push --force` sobre ramas compartidas ni fusionar pull requests propios: aprueba Carlos.
- **Cursos oficiales duplicados:** hasta la fase 6 están en `legacy-django/hub/content/courses/` y en `backend/src/main/resources/content/courses/`. Si tocas uno, toca el otro.

## Lo que Carlos tiene que decidir

Están numeradas en `AVANCES-RAFAEL.md`, sección 2. En corto:

- aprobar que se reemplacen D1, D12, D14 y D15;
- contraseñas: aceptar el hash de Django o que cada persona la restablezca;
- Java 25 en el servidor;
- dependencias nuevas;
- si Django se congela;
- aprobar el sistema de diseño;
- restauración del respaldo: reemplazar o fusionar;
- `view_secret` para Participante;
- revisar T05, T06 y T12;
- cómo recibir la rama.

**Ya decidido** (2-12-2026, según Rafael): el conocimiento del área va dentro de Biblioteca, con cada tema como un curso (`learning_paths.topic`).

## Huecos conocidos

- **GitHub Actions:** los jobs no se han ejecutado, incluido `backend-java-postgres`.
- **Evaluaciones sin datos reales:** el formulario de preguntas y el examen no se probaron con datos reales, porque la base de desarrollo no tiene evaluaciones.
- **Nota del examen:** `Math.round` a un decimal; puede diferir en 0,1 del redondeo bancario de Python.
- **Token tras cambiar la contraseña:** sigue valiendo hasta que vence (1 día).
- **`X-Forwarded-For`:** en `prod` solo es seguro detrás del proxy de T09.
- **Tareas T07 y T08:** la API ya cubre buena parte de ellas (copia de preguntas, intento único, bloqueo y auditoría de acceso). Falta decidir si se cierran o se reescriben.

## Si Carlos pide el corte (fase 6)

1. Respuestas 1, 2 y 3 de Carlos.
2. Despliegue de la API (JAR, perfil `prod`, PostgreSQL) y del build de Angular en el servidor interno.
3. Migración de datos con `MIGRACION-DE-DATOS.md`.
4. Borrar `backend/legacy-django/`, quitar el job de Django del CI y poner al día `README.md`, `AGENTS.md` (hoy describe los comandos de Django) y la arquitectura objetivo.
5. Entrada en la bitácora.
