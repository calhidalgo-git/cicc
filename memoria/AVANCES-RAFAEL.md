# Avances de Rafael en CICC (21-11-2026 al 3-12-2026)

Para: Carlos. Escrito por Rafael el 3 de diciembre de 2026.

Este documento resume todo lo que está en la rama `rafael` y todavía no está en `main`. Son 93 commits sobre `main`, que hoy llega hasta T04. El detalle de cada paso, con la salida real de las pruebas, está en [arquitecto/BITACORA.md](arquitecto/BITACORA.md).

## 1. En una línea

CICC ya tiene una versión nueva completa en **Spring Boot (API) y Angular (pantallas)**, que hace todo lo que hacía Django y algo más. Tiene pruebas, un ensayo de migración de datos que salió con todos los conteos iguales, y todas las pantallas del menú. La app Django sigue intacta en `backend/legacy-django/`. Para pasar a la versión nueva y borrar la anterior (fase 6) faltan tus respuestas.

## 2. Qué necesito de ti

Ordenado por lo que más frena:

1. **Aprobar la migración** (sección 6 de [migracion/PLAN-MIGRACION.md](migracion/PLAN-MIGRACION.md)). Reemplaza las decisiones D1, D12, D14 y D15 de la arquitectura objetivo.
2. **Contraseñas:** hoy la API acepta el hash de Django y lo pasa a BCrypt la primera vez que la persona entra, así que nadie tiene que restablecer nada. ¿Lo dejamos así o prefieres que cada persona la restablezca?
3. **Java en el servidor interno:** la API usa Java 25 (LTS). ¿El servidor lo tiene? Si no, ¿qué versión se permite?
4. **Dependencias nuevas:** ¿las apruebas en bloque o una por una?
   - **API:** Spring Boot 4.1.2, Flyway, springdoc, jsoup 1.21.2 (saneado de HTML), Apache POI 5.4.1 (Excel) y commonmark 0.24.0 (Markdown de la documentación).
   - **Frontend:** Angular 22, Angular Material y ngx-translate.
   - **Django, de la importación de documentación:** `cryptography` y `markdown`.
5. **¿Django sigue en producción hasta el corte, o se congela desde ya?**
6. **Sistema de diseño:** el plan decía que lo aprobaras antes de programar las pantallas. Ya están todas hechas; las decisiones están en [FRONTEND.md](FRONTEND.md), en «Sistema de diseño».
7. **Preguntas menores:**
   - Restaurar un respaldo reemplaza todo el contenido, y se niega si ya hay avance o intentos. ¿Basta para una instalación nueva, o también quieres fusionar con una base en uso?
   - ¿El Participante debe ver las credenciales de prueba de las lecciones? Hoy no tiene `view_secret`: ve el candado y no puede revelarlas.
8. **Revisar T05, T06 y T12**, que siguen «En revisión» en [arquitecto/PLAN.md](arquitecto/PLAN.md) después de las siete rondas de Codex.
9. **Cómo quieres recibir la rama:** un solo pull request `rafael` → `main`, o separarlo por fases. Yo lo abro como me digas.

Lo que ya me dijiste por otro lado y quedó anotado en la bitácora: el conocimiento del área va dentro de Biblioteca, con cada tema como un curso (2-12-2026).

## 3. Qué se hizo, en orden

### 3.1 Tareas del plan del arquitecto (21 al 24-11-2026)

- **T05, cursos al modelo de datos:** los tres cursos pasan a tablas (`LearningPath`, `Lesson`), con slug, HTML saneado (D5), `load_courses` y redirecciones 301 desde `/qa/`. Nada depende ya del título (D6). Están tus decisiones del 22, 23 y 24-11 (veto en D4, opción 2, «no adivinar»).
- **T12, una página con teoría por opción del menú:** `SectionPage` y `SectionBlock`, `load_pages`, edición en el administrador, búsqueda de la teoría y respaldo por slug.
- **T06, roles y permisos:** cuatro roles (Participante, Editor, Evaluador, Administrador), permisos separados, `bootstrap_roles`, `seed_demo` solo en demo y administrador ordenado.
- Las tres pasaron siete revisiones de Codex. Cada corrección está en la bitácora.

### 3.2 Documentación del área como cursos (26-11-2026)

- `import_docs` carga los documentos del área como rutas de aprendizaje, según un manifiesto. **Los documentos y el manifiesto quedan fuera del repositorio.**
- **Contraseñas dentro de los documentos:** se detectan, salen del texto y se cifran con Fernet. La lección muestra un botón; revelar la clave pide `view_secret` y queda en la auditoría.
- **Imágenes:** se guardan cifradas y solo se sirven con sesión iniciada.
- **Resultado local:** 11 rutas, 138 lecciones, 796 imágenes cifradas y 31 datos protegidos.

### 3.3 Fase 0: reestructurar el repositorio (30-11-2026)

- Tres carpetas: `backend/legacy-django/` (Django completo, con su historial gracias a `git mv`), `frontend/` y `memoria/` (toda la documentación).
- La integración continua corre desde la carpeta nueva.
- También quité las evaluaciones de practicantes que había agregado antes.

### 3.4 Fase 1: API Spring Boot y contexto `iam` (30-11 y 2-12-2026)

- Spring Boot 4.1.2, Java 25 y Maven Wrapper, con el estilo de learning-center-platform: DDD por bounded context, CQRS, patrón `Result`, errores RFC 9457, español e inglés y Swagger.
- **Base de datos:** PostgreSQL en `prod`, H2 en desarrollo y pruebas. Flyway crea el esquema (V1 a V10) y Hibernate solo lo valida.
- **Inicio de sesión con JWT:** usuario inexistente, contraseña incorrecta y cuenta inactiva dan el mismo 401, y ni el tiempo de respuesta delata cuál fue.
- **Roles y permisos:** los cuatro roles con la misma matriz que Django, más `manage_users` para el Administrador.
- **Cuentas:** sin registro público (D11), el primer administrador se crea con variables de entorno, y hay cambio de contraseña propio (D13).
- **Bloqueo de inicio de sesión** (reemplaza `django-axes`, D14): 5 fallos por usuario y dirección bloquean 15 minutos.
- **Activar y desactivar cuentas.** Un administrador no puede desactivarse a sí mismo.
- **Auditoría de acceso:** inicio correcto, fallo, bloqueo, cambio de contraseña y activación.
- **Seguro por defecto:** en `prod` no hay valores por defecto para la base ni para la clave JWT.

### 3.5 Fase 2: los demás contextos en la API (30-11 y 2-12-2026)

| Contexto | Qué hace |
|---|---|
| `learning` | Rutas, lecciones y avance; cursos oficiales sembrados al arrancar; mover una lección a otra ruta; temas del conocimiento del área |
| `library` | Recursos, versiones numeradas, filtros, descargas auditadas |
| `content` | Menú con permisos por sección, páginas de teoría editables, `load_pages` |
| `assessment` | Evaluaciones, preguntas e intentos; Excel (plantilla, importación todo o nada, reporte) |
| `vault` | Claves y adjuntos cifrados, compatibles con lo que ya cifró Django (misma `CICC_DATA_KEY`) |
| `audit` | Registro de auditoría |
| `overview` | Búsqueda global, dashboard, respaldo JSON y restauración |

En `assessment` entró lo que pedía T07 y Django no tenía:

- El intento guarda una copia de sus preguntas (D8), así que editar el banco no cambia los intentos ya hechos.
- La base garantiza un solo intento abierto por persona y evaluación (D9); hay una prueba con 8 hilos que empiezan a la vez.
- Límite de intentos.
- Los intentos vencidos se cierran solos.
- El examen nunca manda las respuestas correctas.

`import_docs` también está en la API, y se corre al arrancar.

### 3.6 Fase 3: proyecto Angular y sistema de diseño (30-11-2026)

- Angular 22, Angular Material y ngx-translate, con el estilo del repositorio learning-center.
- **Diseño:** cian y verde, tema claro y oscuro, y un menú lateral agrupado que se colapsa y se vuelve panel en el celular.
- **Sin dependencias externas:** no usa fuentes ni iconos de internet.

### 3.7 Fase 4: todas las pantallas (2 y 3-12-2026)

Escribí doce tareas, de F4-01 a F4-12, en [migracion/FASE4-FRONTEND.md](migracion/FASE4-FRONTEND.md).

| Tarea | Qué es | Quién |
|---|---|---|
| F4-01, F4-01b | Imágenes cifradas y claves dentro de las lecciones | GitHub Copilot |
| F4-02 | Mensaje del bloqueo de 15 minutos en el inicio de sesión | Claude |
| F4-03, F4-04 | Catálogo de rutas, portada y lección con avance | Claude |
| F4-05 a F4-09 (y F4-06b) | Mis lecciones, evaluaciones y examen, resultados, biblioteca y recursos, videoteca, enlaces, búsqueda, temas | GitHub Copilot, revisado por Claude |
| F4-10 | Evaluador: banco de preguntas, Excel, crear y editar evaluaciones, reportes | Claude |
| F4-11 | Administración: usuarios, roles, auditoría, respaldos, cambiar contraseña, editor de teoría | Claude |
| F4-12 | Cierre y documentación | Claude |

Todas las rutas están en [FRONTEND.md](FRONTEND.md), en «Pantallas listas», con el permiso que pide cada una.

Además de las pantallas:

- **Pantallas con permiso:** las de evaluador y administración están cerradas por una guardia. Quien escriba la dirección sin permiso ve «No tienes permiso para esta sección», no la pantalla.
- **Cambio de cuenta:** al cerrar sesión, cuando vence el token o cuando entra otra cuenta en la misma pestaña, se borra todo lo que había cargado la anterior.
- **Errores corregidos de Copilot:** algunos textos de la biblioteca salían como claves (`library.catalog.search`) porque estaban mal ubicados en las traducciones.

### 3.8 Fase 5: migración de datos (2-12-2026)

- `manage.py export_migration` en Django saca un paquete con todo, y la API lo importa con `--cicc.migrate.bundle`. Al terminar compara los conteos tabla por tabla.
- **Ensayo con la base demo:**
  - 14 de 14 conteos iguales;
  - se pudo entrar con una contraseña de Django;
  - las imágenes y las claves se ven.
- **Pasos para el corte:** están en [migracion/MIGRACION-DE-DATOS.md](migracion/MIGRACION-DE-DATOS.md).

## 4. Pruebas

| Parte | Comando | Resultado |
|---|---|---|
| Django | `python manage.py test hub` (con `CICC_DEMO=1`) | 228 pruebas, OK; `ruff check` y `ruff format --check` limpios |
| API sobre H2 | `mvnw -o verify` | 152 pruebas, 0 fallos |
| API sobre PostgreSQL 17.6 local | `mvnw -o verify` | 152 pruebas, 0 fallos, Flyway V1 a V10 |
| Frontend | `ng build` / `ng test` | Sin errores ni advertencias / 45 pruebas, 0 fallos |
| Navegador | Chrome sin ventana (Playwright) contra la API | Todas las pantallas cargan con `admin` y con `alumno`, a 1280 px en tema claro y a 390 px en tema oscuro, sin errores en la consola |

Lo que **no** se probó:

- **Integración continua:** los jobs de GitHub no se han ejecutado todavía, incluido el de PostgreSQL.
- **Evaluaciones con datos reales:** la base de desarrollo no tiene evaluaciones, así que el formulario de preguntas y el examen solo tienen pruebas automáticas. Hace falta crear una evaluación y rendirla.
- **Servidor interno:** nada se corrió ahí.

## 5. Cómo verlo funcionando

Desde PowerShell, en dos terminales:

```powershell
# Terminal 1, desde cicc\backend
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\temurin-25.0.2"
$env:CICC_DATA_KEY = '<la de backend\legacy-django\.env>'   # sin ella no se ven las imágenes ni las claves
.\mvnw.cmd spring-boot:run

# Terminal 2, desde cicc\frontend
npm install
npm start          # http://localhost:4200
```

- **Cuentas de desarrollo:** `admin` / `DemoQA!2026` (Administrador) y `alumno` / `Alumno2026!` (Participante).
- **Swagger:** `http://localhost:8080/swagger-ui/index.html`.
- **Contenido del área:** no está en el repositorio. Hay que importarlo con el manifiesto, como dice [IMPORTAR-DOCUMENTACION.md](IMPORTAR-DOCUMENTACION.md).

## 6. Cosas a tener en cuenta

- **Cursos oficiales duplicados:** hasta el corte, su contenido está dos veces, en `legacy-django/hub/content/courses/` y en `backend/src/main/resources/content/courses/`. Un cambio hay que hacerlo en los dos.
- **Token tras cambiar la contraseña:** un token emitido antes sigue valiendo hasta que vence (1 día). Desactivar la cuenta, en cambio, corta el acceso de inmediato.
- **Dirección para el bloqueo:** en `prod` se toma de `X-Forwarded-For`. Solo es seguro detrás del proxy de T09.
- **Notas del examen:** se redondean hacia arriba a un decimal. En un caso límite puede haber 0,1 de diferencia con Django.
- **Si se pierde `CICC_DATA_KEY`,** las claves y las imágenes cifradas no se pueden recuperar.
- **Celular:** las tablas de Usuarios y Auditoría se deslizan de lado a 390 px.
- **Forma de trabajo:** el trabajo de la migración está en la rama `rafael` y no en ramas `tarea/TNN`, porque está fuera del plan T01 a T12. Cada paso tiene igual su entrada en la bitácora.

## 7. Lo que sigue

- **Fase 6, el corte:**
  1. desplegar la versión nueva en el servidor interno;
  2. migrar los datos con el procedimiento de la fase 5;
  3. borrar `backend/legacy-django/`;
  4. poner al día la documentación.
- **Cuándo:** la hago cuando respondas las preguntas de la sección 2, sobre todo la 1, la 2 y la 3.
- **Pendientes del plan original:** T08, T09, T10 y T11 siguen «Pendiente». Buena parte de T07 y T08 ya quedó resuelta en la API (copia de preguntas, intento único, bloqueo de inicio de sesión, auditoría de acceso). Habría que decidir si esas tareas se cierran con la versión nueva o se reescriben.
