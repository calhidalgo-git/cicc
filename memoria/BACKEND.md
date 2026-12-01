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
| `POST /api/v1/tokens` | Público | 200 con token, roles y permisos; 400 si falta un dato; 401 si el usuario no existe, la contraseña es incorrecta o la cuenta está inactiva (siempre el mismo mensaje) |
| `POST /api/v1/users` | `manage_users` | 201; 400 si falla la política de contraseñas o el rol no existe; 409 si el usuario ya existe |
| `GET /api/v1/users` | `manage_users` | 200 |
| `GET /api/v1/users/{id}` | `manage_users` | 200 o 404 |
| `GET /api/v1/users/me` | Cualquier usuario autenticado | 200 con roles y permisos; el frontend arma el menú con esto |
| `PUT /api/v1/users/me/password` | Cualquier usuario autenticado | 204; 400 si la contraseña actual está mal o la nueva no cumple la política |
| `GET /api/v1/roles` | `manage_users` | 200 con los cuatro roles y sus permisos |

No hay registro público: las cuentas las crea un administrador (D11). La política de contraseñas es la misma de los validadores de Django: al menos 8 caracteres, no solo dígitos y distinta del usuario.
