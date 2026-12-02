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
  shared/     clases base (BaseEntity, BaseApi, BaseAssembler, BaseForm), layout, cambio de tema y de idioma, página no encontrada
  iam/        usuario, login, token, interceptor y guardia de rutas
  content/    menú desde /navigation y teoría de cada sección
  overview/   dashboard
```

Cada contexto tiene `domain/model` (entidades con campos `#` y get/set), `infrastructure` (responses, assemblers, api), `application` (store con signals) y `presentation` (rutas y vistas). Cada componente tiene sus tres archivos: `.ts`, `.html` y `.css`.

Diferencia deliberada con el estilo del curso: los textos de la interfaz van con mayúsculas normales del español, no todo en minúsculas.

## Sesión

- `POST /api/v1/tokens` devuelve el JWT, que se guarda en `localStorage` (`cicc.token`). El interceptor lo manda como `Authorization: Bearer` a toda llamada a `/api/v1`.
- Si la API responde 401 (token vencido, cuenta desactivada), se borra el token y se vuelve al login con el aviso de sesión terminada.
- `authGuard` protege todo menos `/sign-in` y conserva la dirección pedida en `returnUrl`.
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

| Ruta | Qué muestra |
|---|---|
| `/sign-in` | Panel de marca y formulario, con errores en español y aviso de sesión vencida |
| `/dashboard` | Saludo, cifras (recursos, lecciones completadas, evaluaciones y áreas), rutas, próximo desafío y recursos publicados |
| `/paths` | Catálogo de rutas por área, con búsqueda, filtro de área y avance total y por ruta |
| `/paths/:slug` | Portada: introducción, lecciones con ✓ y botón Empezar, Continuar o Repasar |
| `/paths/:slug/lessons/:position` | Lección con imágenes cifradas y claves protegidas, anterior y siguiente, y «Marcar como completada», que actualiza el avance sin recargar |
| `/<sección>` | Las demás secciones del menú, mientras se migran: su teoría (`/section-pages`) y un aviso de que están en migración |
| `/p/<sección>` | Redirige a `/<sección>`, para no romper los enlaces de Django |

Las pantallas propias de cada sección se hacen en la fase 4 ([migracion/FASE4-FRONTEND.md](migracion/FASE4-FRONTEND.md)). El contexto `learning/` tiene las rutas y las lecciones.

## Contenido de las lecciones

`app-rich-content` muestra el HTML de la API:

- Las imágenes `/privado/<sha256>/` se descargan con el token (4 a la vez) y se muestran como `blob:`.
- `⟦secreto:N⟧` se cambia por un botón para revelar la clave, solo para quien tiene `view_secret`.
- Los enlaces `#ancla` de los documentos importados desplazan la página hasta el encabezado, que se busca por su texto porque el saneador quita los `id`. Sin esto, la `<base href="/">` llevaba al dashboard.
- Los enlaces largos se cortan (`overflow-wrap: anywhere`) y las imágenes no pasan del ancho de la tarjeta.
