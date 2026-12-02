# Fase 4: pantallas del frontend Angular

Instrucciones para el agente que programa el frontend (GitHub Copilot u otro). La API ya está terminada y probada: aquí solo se construye la interfaz en `frontend/` que la consume. Fecha: 2-12-2026.

## Antes de empezar

1. Lee [`../FRONTEND.md`](../FRONTEND.md) (arquitectura, sesión y sistema de diseño) y [`../BACKEND.md`](../BACKEND.md) (cada endpoint con sus permisos y respuestas). Si este archivo y `BACKEND.md` no coinciden, manda `BACKEND.md`.
2. **No cambies nada en `backend/`.** Si una pantalla necesita algo que la API no da, anótalo en la sección «Dudas» al final de este archivo y sigue con la siguiente tarea.
3. Haz las tareas **en orden**, una por commit, en la rama `rafael`. Mensaje en español: `Fase 4: <tarea>`. No hagas push ni abras pull requests: eso lo hace Rafael.
4. Arranca la API y el front así (PowerShell):

   ```powershell
   # Terminal 1, desde backend/
   $env:JAVA_HOME = "$env:USERPROFILE\.jdks\temurin-25.0.2"
   $env:CICC_DATA_KEY = '<la de backend/legacy-django/.env>'   # sin ella no se ven imágenes ni claves
   .\mvnw.cmd spring-boot:run

   # Terminal 2, desde frontend/
   npm start          # http://localhost:4200, /api pasa al puerto 8080
   ```

   La base de desarrollo (`backend/data/`) ya tiene el contenido real del área: 14 rutas, 138 lecciones con imágenes y claves protegidas. Cuentas: `admin` / `DemoQA!2026` (Administrador) y `alumno` / `Alumno2026!` (Participante). Swagger: `http://localhost:8080/swagger-ui/index.html`.

## Reglas del código

- **Estilo learning-center**, igual que lo que ya existe. Cada bounded context tiene `domain/model` (entidades con campos `#` y get/set, que implementan `BaseEntity`), `infrastructure` (`*-response.ts`, `*-assembler.ts`, `*-api.ts`), `application` (store `@Injectable({ providedIn: 'root' })` con `signal` privados `#…Signal` expuestos con `asReadonly()`) y `presentation` (`*.routes.ts` y `views/<nombre>/` con `.ts`, `.html` y `.css`). Copia la forma de `content/` y `overview/`.
- Componentes standalone, `inject()`, control de flujo `@if` / `@for`, Angular Material. **No agregues dependencias nuevas** a `package.json`.
- Las rutas de la API van en `src/environments/environment.ts` **y** en `environment.development.ts` como `platformProvider<Nombre>EndpointPath`, igual que las existentes.
- **Textos:** todo texto visible va en `public/i18n/es.json` y `en.json` y se usa con el pipe `translate`. Español con mayúsculas normales (no todo en minúsculas). Los nombres que manda la API (títulos de rutas, lecciones, secciones) se muestran tal cual.
- **Diseño:** usa las variables existentes (`--cicc-space-*`, `--cicc-soft-primary`, radios de 16 px y 12 px), tema claro y oscuro, y pantallas de 390 px. Nada de fuentes ni iconos externos: los iconos son los símbolos del menú (◈ ▤ ▷ ⌘ …).
- **Errores de la API:** vienen en RFC 9457. Muestra `detail` (ya viene traducido según `Accept-Language`) y usa `code` / `details` para decidir. 401 lo maneja el interceptor; 403 → «No tienes permiso para esta sección»; 404 → «No encontrado».
- **HTML de la API:** `bodyHtml`, `introHtml` y los bloques ya vienen saneados en el servidor. Muéstralos con `[innerHTML]`, después de procesarlos con el componente de la tarea F4-01.
- No escribas datos reales de la organización en el código, las pruebas ni los textos. Usa datos ficticios.

## Tareas

### F4-01. Contenido protegido: imágenes y claves

Todas las pantallas de lecciones y teoría lo necesitan, por eso va primero.

- **Imágenes.** El HTML trae `<img src="/privado/<sha256>/">`. El navegador no manda el token en un `<img>`, así que esa dirección no funciona directo. Crea `shared/presentation/components/rich-content/` (`app-rich-content`, input `html`) que:
  1. inserte el HTML;
  2. busque cada `img[src^="/privado/"]`, saque la clave de 64 caracteres y la pida con `HttpClient` a `GET /api/v1/private-assets/{sha256}` con `responseType: 'blob'` (el interceptor pone el token);
  3. reemplace el `src` por `URL.createObjectURL(blob)` y libere esas URL en `ngOnDestroy`;
  4. mientras carga, muestre un fondo neutro del tamaño de la imagen; si falla, el texto «Imagen no disponible».

  Pide las imágenes de a pocas a la vez (máximo 4 en paralelo): hay lecciones con más de 100.
- **Claves.** El texto trae marcas `⟦secreto:N⟧`. El mismo componente las cambia por un botón «🔒 Ver dato protegido». Al pulsarlo hace `POST /api/v1/secrets/{N}/revelations` y muestra `value` en línea con un botón «Copiar». Si responde 403, el botón dice «Sin permiso para ver este dato» y queda deshabilitado. Un Participante no tiene `view_secret`: no muestres el botón activo si en `/users/me` no está ese permiso. El valor nunca se guarda en `localStorage` ni en el store.
- Úsalo también en la teoría de `section-pending`.

**Terminado cuando:** con `admin`, la lección 1 de `bn-03-inicio-de-dia` muestra todas sus capturas (más de 100) y una lección con claves deja revelar y copiar una (para encontrarla, `GET /api/v1/search?q=secreto` devuelve las lecciones que tienen marcas `⟦secreto:N⟧`); con `alumno` las imágenes se ven y las claves aparecen bloqueadas.

#### F4-01b. Correcciones a F4-01 (revisión del 2-12-2026)

El commit `53b71c5` funciona y sus pruebas pasan, pero tiene tres problemas visibles. Corrígelos en un commit `Fase 4: F4-01b` antes de F4-02:

1. **El CSS del componente no se aplica.** Angular limita el CSS de cada componente a su plantilla (en el build queda `.rich-content-secret-button[_ngcontent-%COMP%]`). Los botones de clave, el botón «Copiar», el fondo de carga y el aviso «Imagen no disponible» se crean por código, no llevan esa marca y salen sin estilo. En `rich-content.ts` pon `encapsulation: ViewEncapsulation.None` y prefija todas las reglas de `rich-content.css` con `.rich-content` para que no afecten al resto de la página.
2. **La teoría perdió sus estilos.** `section-pending` usaba `<div class="rich-text">`, que tiene estilos globales en `src/styles.css` (encabezados, interlineado, código, tablas). El contenedor de `rich-content.html` solo tiene `class="rich-content"`. Ponle `class="rich-text rich-content"`.
3. **Las imágenes anchas se salen de la pantalla.** Las capturas de las lecciones miden hasta unos 6 pulgadas y no hay límite de ancho. Agrega a `src/styles.css`:

   ```css
   .rich-text img {
     max-width: 100%;
     height: auto;
   }
   ```

   Y para las tablas anchas en móvil, que se desplacen dentro de su contenedor en lugar de ensanchar la página (por ejemplo, `display: block; overflow-x: auto;` en `.rich-text table`).

**Terminado cuando:** `npm run build` no falla; en el CSS compilado las reglas `.rich-content-…` ya no llevan `[_ngcontent-…]`; con `admin`, el botón «🔒 Ver dato protegido» se ve con fondo y borde, y una captura ancha no supera el ancho de la tarjeta a 390 px. Agrega al `spec` una prueba de que el contenedor tiene las clases `rich-text` y `rich-content`.

### F4-02. Login: mensaje de bloqueo

> **Hecha** por Claude Code el 2-12-2026, junto con F4-03 y F4-04 (pedido de Rafael). Sigue con F4-05.

`POST /api/v1/tokens` responde **429** después de 5 fallos (usuario e IP) durante 15 minutos, con `code: "TOO_MANY_REQUESTS"`, `details` igual a los minutos que faltan y `detail` ya traducido. Hoy el login muestra «Usuario o contraseña incorrectos» para todo. Muestra el `detail` del 429 y deshabilita el botón «Entrar» hasta que pasen esos minutos. 401 sigue con el mensaje actual.

### F4-03. Rutas de aprendizaje (`/paths`) y portada de una ruta (`/paths/:slug`)

Contexto nuevo `learning/`.

- `GET /api/v1/learning-paths` → lista de `{ id, slug, title, area, description, position, official, topic, lessonCount, completedCount, percent }`. Tarjetas agrupadas por área (Mainframe, Distribuido, Transversal), con barra de avance y la marca «Oficial» si `official`. Filtro por área y búsqueda por título en el cliente.
- `GET /api/v1/learning-paths/{slug}` → `{ …, introHtml, lessons: [{ id, position, title, completed }], completedCount, percent }`. Portada con la introducción (`app-rich-content`), el avance y la lista de lecciones con ✓ en las completadas. El botón «Continuar» abre la primera lección sin completar.

### F4-04. Lección (`/paths/:slug/lessons/:position`)

- `GET /api/v1/learning-paths/{slug}/lessons/{position}` → `{ id, learningPathSlug, learningPathTitle, position, number, total, title, bodyHtml, completed, previousPosition, nextPosition }`.
- Arriba: migas «Ruta › Lección N de total» y barra de avance. Al centro: `app-rich-content`. Abajo: «Anterior» y «Siguiente» (según `previousPosition` / `nextPosition`) y «Marcar como completada» → `POST /api/v1/lessons/{id}/completions` (repetirlo no cambia nada). Después de completar, el botón cambia a «Completada ✓» y se actualiza el avance de la ruta y del tema sin recargar.
- Lecturas largas: ancho máximo de lectura cómodo (unos 75 caracteres), tablas con desplazamiento horizontal en móvil y `pre` con fondo y desplazamiento.

### F4-05. Mis lecciones (`/lessons`)

`GET /api/v1/lessons` → `[{ id, learningPathSlug, learningPathTitle, position, title, completed }]`. Lista agrupada por ruta, con filtro «Todas / Pendientes / Completadas», y cada fila abre la lección de F4-04.

### F4-06. Biblioteca con el conocimiento del área (`/library` y `/<tema>`)

**Decisión de Rafael, aprobada por Carlos el 2-12-2026:** «Conocimiento del área» y sus temas van dentro de Biblioteca, y **cada tema funciona como un curso** que agrupa sus rutas, con lecciones y avance.

- El menú ya lo resuelve: la API manda `group` y `parent` en `/navigation`. Los 10 temas (`knowledge`, `environment`, `mainframe`, `distributed`, `lifecycle`, `tools`, `procedures`, `incidents`, `glossary`, `components`) tienen `parent: "library"`, y `layout` los dibuja debajo de Biblioteca. No lo cambies.
- `GET /api/v1/knowledge-topics` → `[{ slug, label, courses: [{ id, slug, title, area, lessonCount, completedCount, percent }], lessonCount, completedCount, percent }]`, en el orden del menú.
- **`/library`**, en dos partes:
  1. «Conocimiento del área»: una tarjeta por tema con su nombre, cuántos cursos y lecciones tiene y su barra de avance. Los temas sin cursos se muestran apagados con «Próximamente», pero se pueden abrir (tienen teoría).
  2. «Recursos»: el catálogo de F4-07.
- **`/<tema>`** (por ejemplo `/mainframe`): reemplaza `section-pending` para esos 10 slugs. Muestra la teoría del tema (`GET /api/v1/section-pages/{slug}`, que puede venir con `empty: true`), luego sus cursos como tarjetas con avance (cada una abre `/paths/:slug` de F4-03) y el avance total del tema. Sin cursos y sin teoría: estado vacío «Este tema todavía no tiene contenido».
- Quien tiene `change_learningpath` (Editor, Administrador) ve en la portada de una ruta un selector «Tema de la biblioteca» con los 10 temas y «Ninguno» → `PUT /api/v1/learning-paths/{id}/topic` con `{"topic": "<slug>"}` o `{"topic": null}`.

**Terminado cuando:** con `alumno`, `/mainframe` muestra 5 cursos y 67 lecciones; completar una lección de `bn-03-inicio-de-dia` sube el avance en la lección, en la ruta, en `/mainframe` y en `/library`.

### F4-07. Recursos, videoteca y enlaces (`/library`, `/videos`, `/links`, `/resources/:id`)

Contexto nuevo `library/`.

- `GET /api/v1/resources?q=&area=&kind=` → `[{ id, title, displayTitle, area, kind, displayKind, description, url, published, learningPathId, learningPathSlug, versionCount }]`. Videoteca es `kind=Video` y Enlaces es `kind=Enlace`. Búsqueda (con un retardo de 300 ms), filtro de área, «Limpiar» y estado sin resultados.
- Tarjeta: usa `displayTitle` y `displayKind`. Si trae `learningPathSlug`, abre esa ruta. Si trae `url`, abre en otra pestaña con `rel="noopener noreferrer"`. Si no, va al detalle.
- `GET /api/v1/resources/{id}` → recurso con `versions: [{ id, number, notes, hasFile, fileName, createdAt }]`. Detalle con descripción y versiones. «Descargar» hace `GET /api/v1/resource-versions/{id}/file` como blob y lo guarda con `fileName` (no sirve un `<a href>` directo, por el token).
- Con `change_resource`, la lista pide `all=true` y marca «No publicado».

### F4-08. Evaluaciones, examen y resultados

Contexto nuevo `assessment/`.

- **`/assessments`:** `GET /api/v1/assessments` → `[{ id, title, area, minutes, passScore, maxAttempts, questionCount, attemptsUsed, attemptsLeft, openAttemptId, passed, canStart }]`. El botón dice «Reanudar» si hay `openAttemptId`, «Iniciar» si `canStart`, o está deshabilitado con «Sin intentos disponibles». Muestra «Aprobada ✓» si `passed`.
- **Iniciar:** `POST /api/v1/assessments/{id}/attempts` → 201 (nuevo) o 200 (el abierto): ve a `/attempts/:id`. 403 = sin intentos.
- **`/attempts/:id` abierto:** `GET /api/v1/attempts/{id}` → `{ id, assessmentTitle, startedAt, deadline, finished: false, questions: [{ id, text, options }], answers }`. Pantalla limpia: una pregunta a la vez o todas en columna, opciones de radio, contador regresivo visible hasta `deadline` (hora del servidor) y barra de progreso de respondidas.
  - **Autoguardado:** cada cambio hace `PUT /api/v1/attempts/{id}/answers` con un objeto plano `{ "<questionId>": <índice entero> }` (solo enteros), con un retardo de 800 ms. Muestra «Guardado hh:mm:ss» o «Sin conexión, reintentando».
  - **409:** con `details: "expired"` el intento ya se calificó: ve a resultados con el aviso «Se acabó el tiempo». Con `details: "closed"`, ve a resultados.
  - **Enviar:** un diálogo de confirmación de Angular Material (nunca `confirm()` del navegador) y luego `POST /api/v1/attempts/{id}/submissions`. Al llegar a 0 el contador, envía solo.
- **`/attempts/:id` cerrado:** `{ score, passed, results: [{ questionId, text, options, chosen, correct, correctOption, explanation, right }] }`. Puntaje grande, «Aprobado» o «No aprobado» según `passed`, aciertos, errores y omitidas (`chosen` nulo), y cada pregunta con su explicación.
- **`/results`:** `GET /api/v1/attempts` → `[{ id, assessmentId, assessmentTitle, area, score, passed, startedAt }]`. Historial, y cada fila abre `/attempts/:id`.

### F4-09. Búsqueda global (`/search?q=`)

El buscador de la cabecera ya navega aquí. `GET /api/v1/search?q=` → `{ query, resources, lessons, paths, theory, assessments }`. Resultados por grupos con su cantidad, resaltando el texto buscado. Cada resultado abre su pantalla (lección → F4-04, ruta → F4-03, teoría → `/<slug>`, recurso → F4-07, evaluación → `/assessments`).

### F4-10. Pantallas del Evaluador

- **`/questions`** (`change_question`): `GET /api/v1/questions`, tabla con filtro por evaluación. Crear con `POST /api/v1/assessments/{id}/questions` y editar con `PUT /api/v1/questions/{id}`, usando `{ text, options: [...], correct, explanation }` (`correct` es el índice desde 0). «Descargar plantilla» → `GET /api/v1/question-imports/template` (blob). «Importar Excel» → `POST /api/v1/question-imports` multipart `file`; un 400 trae el motivo en `detail` y no importa nada.
- **Evaluaciones** (`add_assessment` / `change_assessment`): en `/assessments`, crear y editar con `{ title, area, minutes, passScore, maxAttempts }`.
- **`/reports`** (`view_reports`): resumen con lo que ya da `/api/v1/assessments` y `/api/v1/attempts` del usuario, y «Exportar intentos» → `GET /api/v1/reports/attempts` (blob `.xlsx`). No agregues librerías de gráficos: si hace falta un gráfico, de barras con CSS.

### F4-11. Administración

- **`/users`** (`manage_users`): `GET /api/v1/users`, tabla con usuario, nombre, roles y estado. «Nuevo usuario» → `POST /api/v1/users` `{ username, password, fullName, roles: ["ROLE_EDITOR"] }`, mostrando la política de contraseñas (mínimo 8, no solo números y distinta del usuario). «Activar / Desactivar» → `PUT /api/v1/users/{id}/activation` `{ "active": false }`. Un 422 significa que un administrador intentó desactivarse a sí mismo. No hay borrado de cuentas.
- **`/roles`** (`manage_users`): `GET /api/v1/roles`, cada rol con sus permisos, solo lectura.
- **`/audit`** (`view_audit`): `GET /api/v1/audit-records?limit=100`, tabla con fecha en hora de Lima (`America/Lima`), usuario y acción, y selector de 100, 250 o 500.
- **`/backups`** (`export_backup`): «Descargar respaldo» → `POST /api/v1/backups` (blob `cicc-content-backup.json`). «Restaurar» → `POST /api/v1/backups/restorations` multipart `file`, con un diálogo que advierte que solo funciona en una instalación nueva. Muestra las filas restauradas por tabla, o el `detail` del 400 o el 409.
- **Cambiar mi contraseña:** en el menú del usuario de la cabecera → `PUT /api/v1/users/me/password` `{ currentPassword, newPassword }`.
- **Editar teoría** (`change_sectionpage`): en `section-pending` y en `/<tema>`, el botón «Editar contenido» abre un formulario con título, introducción y bloques (título + HTML), que se pueden agregar, quitar y reordenar → `PUT /api/v1/section-pages/{slug}` `{ title, introHtml, blocks: [{ title, bodyHtml }] }`.

### F4-12. Cierre

- `section-pending` solo queda para `/settings`: su teoría y un aviso de que la configuración se hace en el servidor.
- Actualiza [`../FRONTEND.md`](../FRONTEND.md): pantallas listas, contextos nuevos y cómo se resolvieron las imágenes y las claves.
- Cambia la fase 4 a «En revisión» en [`PLAN-MIGRACION.md`](PLAN-MIGRACION.md) y agrega tu entrada en [`../arquitecto/BITACORA.md`](../arquitecto/BITACORA.md), con el formato de las anteriores y la salida real de las verificaciones.

## Verificación de cada tarea

1. `npm run build` sin errores ni advertencias nuevas (el límite de CSS por componente es 6 kB).
2. `npm test`, si la tarea agregó pruebas. Agrega pruebas a los stores y a `app-rich-content` (claves e imágenes con `HttpTestingController`).
3. Recorrido a mano con `admin` y con `alumno`, en tema claro y oscuro y a 390 px de ancho, sin errores en la consola, salvo los 401 y 429 que pruebes a propósito.
4. Ningún rol ve un botón para algo que la API le negaría: decídelo con los permisos de `/users/me`.

## Fuera de alcance

- Cambios en la API, la base de datos o `backend/legacy-django/`.
- Un editor de texto enriquecido (la teoría y las lecciones se editan como HTML).
- La fase 5 (migración de datos) y la fase 6 (corte): ya están hechas en el backend o las hace Rafael.

## Dudas

(Anota aquí lo que la API no permita hacer, con la tarea y lo que faltaría.)
