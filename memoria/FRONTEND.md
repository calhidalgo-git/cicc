# CICC: frontend en Angular

Es el frontend nuevo de CICC (fases 3 y 4 de [migracion/PLAN-MIGRACION.md](migracion/PLAN-MIGRACION.md)). El código está en `frontend/` y consume la API de `backend/` (ver [BACKEND.md](BACKEND.md)).

## Arrancar en desarrollo

1. Levanta la API: desde `backend/`, en la misma consola de PowerShell define `$env:CICC_DATA_KEY` con la misma clave Fernet usada para cifrar el contenido importado y ejecuta `.\mvnw.cmd spring-boot:run` (puerto 8080, usuario `admin` / `DemoQA!2026`). Sin esa variable no se pueden leer las imágenes ni revelar los datos protegidos. No generes una clave nueva ni la guardes en el repositorio.
2. Desde `frontend/`: `npm install` la primera vez y después `npm start`. Se abre en `http://localhost:4200`. `proxy.conf.json` pasa `/api` al puerto 8080, así que no hace falta CORS en desarrollo.

Hace falta Node 22.22.3 o 24.15 en adelante. `npm run build` deja la versión de producción en `dist/cicc-frontend/`. En el servidor se publica detrás del mismo proxy que la API, con `/api` apuntando al backend.

## Arquitectura

Es el estilo del repositorio learning-center, por bounded context:

```
src/app/
  shared/      clases base (BaseEntity, BaseApi, BaseAssembler, BaseForm), layout, tema e idioma, página no encontrada
               y sin permiso, diálogo de confirmación, descarga de blobs (file-download) y SessionCleanup
  iam/         usuario, login, token, interceptor, guardias; cuentas, roles y cambio de contraseña
  content/     menú desde /navigation, teoría de cada sección y su editor
  overview/    dashboard y respaldos
  learning/    rutas, lecciones, mis lecciones, biblioteca y temas del conocimiento
  library/     recursos, videoteca, enlaces y detalle con versiones
  assessment/  evaluaciones, examen, resultados, banco de preguntas y reportes
  search/      búsqueda global
  audit/       registro de auditoría
```

Cada contexto tiene `domain/model` (entidades con campos `#` y get/set), `infrastructure` (responses, assemblers, api), `application` (store con signals) y `presentation` (rutas y vistas). Cada componente tiene sus tres archivos: `.ts`, `.html` y `.css`.

Diferencia deliberada con el estilo del curso: los textos de la interfaz van con mayúsculas normales del español, no todo en minúsculas.

## Sesión

- `POST /api/v1/tokens` devuelve el JWT, que se guarda en `localStorage` (`cicc.token`). El interceptor lo manda como `Authorization: Bearer` a toda llamada a `/api/v1`.
- Si la API responde 401 (token vencido, cuenta desactivada), se borra el token y se vuelve al login con el aviso de sesión terminada.
- `authGuard` protege todo menos `/sign-in` y conserva la dirección pedida en `returnUrl`.
- `permissionGuard('<permiso>')` cierra las pantallas de evaluador y de administración: quien no tiene el permiso ve «No tienes permiso para esta sección» (`/forbidden`). Espera a que llegue `/users/me` después de recargar. Los botones de cada pantalla también se muestran según los permisos de `/users/me`.
- `SessionCleanup` vacía todos los stores cuando cambia la persona: al cerrar sesión, cuando vence el token (el interceptor llama a `clearSession()`) y cuando entra otra cuenta en la misma pestaña. Después vuelve a pedir el menú.
- El menú solo muestra las secciones que el rol puede abrir (lo decide la API).

## Sistema de diseño

- **Color:** Material 3 con primario cian y terciario verde. La marca usa un degradado fijo `#00838f → #1fa866`. Las superficies suaves mezclan el primario al 12 % con la tarjeta (`--cicc-soft-primary`), para no usar el `primary-container` neón de la paleta.
- **Temas:** claro (tarjetas blancas sobre `#f3f6f8`) y oscuro. Al principio sigue al sistema, y después se recuerda en `localStorage` (`cicc.theme`).
- **Tipografía:** la del sistema (Segoe UI en Windows), sin fuentes de Google, porque el servidor es de intranet.
- **Iconos:** los símbolos del menú que manda la API (◈ ▤ ▷ …), sin fuentes de iconos externas.
- **Forma:** tarjetas de 16 px, botones y campos de 12 px, sombras suaves, espaciado de 4 a 48 px (`--cicc-space-1` a `--cicc-space-7`).
- **Estructura:** menú lateral agrupado (Inicio, Aprender, Conocimiento del área, Evaluar, Administrar) que se colapsa a iconos. En pantallas de menos de 900 px pasa a un panel que se abre con ☰.
- **Accesible:** foco visible, `aria-label` en los controles con símbolos y movimiento reducido si el sistema lo pide.
- **Idiomas:** español por defecto e inglés (`public/i18n/es.json` y `en.json`), recordado en `localStorage` (`cicc.lang`).

## Pantallas listas

Todas las secciones del menú tienen su pantalla (fase 4, [migracion/FASE4-FRONTEND.md](migracion/FASE4-FRONTEND.md)).

| Ruta | Qué muestra | Permiso |
|---|---|---|
| `/sign-in` | Panel de marca y formulario, con errores en español, aviso de sesión vencida y del bloqueo de 15 minutos | — |
| `/dashboard` | Saludo, cifras, rutas, próximo desafío y recursos publicados | — |
| `/search?q=` | Resultados por grupos con el texto resaltado | — |
| `/library` | Temas del conocimiento del área como cursos con avance, y el catálogo de recursos | — |
| `/<tema>` | Teoría del tema, sus cursos con avance y el avance total (los 10 temas de Biblioteca) | — |
| `/videos`, `/links` | Recursos de tipo Video o Enlace, con búsqueda y filtro de área | — |
| `/resources/:id` | Detalle con versiones y «Descargar» (blob con token) | — |
| `/paths`, `/paths/:slug` | Catálogo de rutas y portada; con `change_learningpath`, el selector de tema | — |
| `/paths/:slug/lessons/:position` | Lección con imágenes cifradas y claves, anterior y siguiente, «Marcar como completada» | — |
| `/lessons` | Mis lecciones agrupadas por ruta, con filtro Todas, Pendientes y Completadas | — |
| `/assessments` | Catálogo con Iniciar o Reanudar; crear y editar con `add_assessment` / `change_assessment` | — |
| `/attempts/:id` | Examen con contador, autoguardado y envío, o resultados con explicaciones | Dueño |
| `/results` | Historial de intentos | — |
| `/questions` | Banco de preguntas con filtro, alta, edición, plantilla e importación de Excel | `change_question` |
| `/reports` | Resumen con barras en CSS y «Exportar intentos» (`.xlsx`) | `view_reports` |
| `/users` | Cuentas con alta (política de contraseñas a la vista) y activar o desactivar | `manage_users` |
| `/roles` | Los cuatro roles con sus permisos, solo lectura | `manage_users` |
| `/audit` | Últimos 100, 250 o 500 registros en hora de Lima | `view_audit` |
| `/backups` | Descargar el respaldo JSON y restaurarlo con confirmación | `export_backup` |
| `/settings` | Su teoría y el aviso de que la configuración se hace en el servidor | `manage_users` |
| `/p/<sección>` | Redirige a `/<sección>`, para no romper los enlaces de Django | — |

- **Editar teoría:** con `change_sectionpage`, «Editar contenido» en `/settings` y en cada tema abre un formulario con título, introducción y bloques en HTML, que se agregan, quitan y reordenan (`PUT /section-pages/{slug}`).
- **Cambiar mi contraseña:** en el menú del usuario de la cabecera.
- **Errores:** se muestra el `detail` de la API (RFC 9457, ya traducido) y, si no hay, un texto propio. Para las descargas, el `detail` se lee del blob.

## Contenido de las lecciones

`app-rich-content` muestra el HTML de la API:

- Las imágenes `/privado/<sha256>/` se descargan con el token (4 a la vez) y se muestran como `blob:`.
- `⟦secreto:N⟧` se cambia por un botón para revelar la clave, solo para quien tiene `view_secret`.
- Los enlaces `#ancla` de los documentos importados desplazan la página hasta el encabezado, que se busca por su texto porque el saneador quita los `id`. Sin esto, la `<base href="/">` llevaba al dashboard.
- Los enlaces largos se cortan (`overflow-wrap: anywhere`) y las imágenes no pasan del ancho de la tarjeta.
- Las descargas (versiones de recursos, plantilla y reporte de Excel, respaldo) también van con el token: se piden como blob y se guardan con `saveBlob()`, porque un `<a href>` directo no lleva el encabezado `Authorization`.
