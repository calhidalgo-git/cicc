# CICC_MIX: Django con lo mejor de la versión Java

CICC_MIX parte de la app Django de la rama `rafael` (`backend/legacy-django/`) y le agrega el menú, la distribución, las funciones, la seguridad y el diseño de la versión Spring Boot y Angular que hizo Rafael. Así el proyecto queda en un solo lenguaje y una sola aplicación, que corre en cualquier servidor con Python 3.12, y conserva el administrador de Django.

Decisión de Carlos (5-12-2026): CICC_MIX es el producto principal; la versión Java queda congelada como referencia. El formato del respaldo y `export_migration` siguen sirviendo de puente si algún día se quiere pasar a Java.

## Qué se trajo de la versión Java

### Diseño y estructura

| Java + Angular | CICC_MIX |
|---|---|
| Material 3 cian y verde, degradado `#00838f → #1fa866`, tarjetas de 16 px | `static/cicc.css`, con los mismos valores de color (`--mat-sys-*`) |
| Tema claro y oscuro, recordado en `localStorage` (`cicc.theme`) | Igual, con `static/shell.js` |
| Menú agrupado (Inicio, Aprender, Evaluar, Administrar) | `MENU_GROUPS` en `hub/permissions.py` |
| Temas del área y mapa de componentes dentro de Biblioteca, plegables | `MENU_CHILDREN`; se abre solo si estás en uno de esos temas |
| Menú que se colapsa a iconos; panel con ☰ en pantallas de menos de 900 px | Igual |
| Cabecera con búsqueda, tema, idioma y menú del usuario | Igual (`templates/base.html`) |
| Inicio de sesión con panel de marca | `templates/login.html` |
| Español e inglés (`es.json`, `en.json`) | Los mismos archivos en `hub/translations/`, con la etiqueta `{% t 'clave' %}` |

`NAV` conserva su orden original porque la migración 0009 y sus pruebas dependen de él; el menú lateral se arma con los grupos.

### Seguridad

| Java | CICC_MIX |
|---|---|
| 5 fallos por usuario y dirección bloquean 15 minutos (D14) | Modelo `LoginFailure` y `hub/services/security.py`. Se configura con `CICC_LOGIN_MAX_FAILURES` y `CICC_LOGIN_LOCK_MINUTES` |
| Usuario inexistente, contraseña incorrecta y cuenta inactiva: el mismo mensaje y el mismo tiempo | Igual (el backend de Django ya calcula un hash para el usuario inexistente) |
| Dirección real detrás del proxy con `X-Forwarded-For` | Solo con `CICC_TRUST_PROXY=1` |
| Auditoría de acceso: inicio correcto, fallo, bloqueo, cambio de contraseña, activación | Igual, más el cierre de sesión |
| Cambio de contraseña propio | `/cuenta/contrasena/`. A diferencia del token de Java, cambiarla cierra las demás sesiones de la cuenta |
| Token de 1 día | Sesión de 1 día (`SESSION_COOKIE_AGE`) |
| Alta de usuarios con política de contraseñas a la vista | `/usuarios/nuevo/`, con los validadores de Django (mínimo 10 caracteres, más estrictos que Java) |
| Activar y desactivar cuentas; nadie se desactiva a sí mismo; reactivar levanta el bloqueo | Igual |
| Excel: más de 20 MB descomprimidos o 200 partes se rechaza; fórmulas neutralizadas en el reporte | Igual (`check_xlsx_archive`, `safe_cell`) |

Los bloqueos se ven en el administrador (`Inicios de sesión fallidos`); borrar uno desbloquea ese usuario y dirección.

### Funciones

| Pantalla | Qué se agregó |
|---|---|
| Vista general | Saludo según la hora, cifras con avance, rutas, próximo desafío y recursos recientes |
| Biblioteca | Los temas del área como cursos con avance, más el catálogo de recursos con «Nuevo recurso» |
| Temas (`/p/<tema>/`) | Teoría, cursos del tema con avance y recursos |
| Rutas | Tarjetas con avance; crear y editar rutas; tema de la Biblioteca (campo `topic`, migración 0017) |
| Lecciones | Crear y editar; mover una lección a otra ruta conservando el avance |
| Mis lecciones | Agrupadas por ruta, con filtro Todas, Pendientes y Completadas |
| Recursos | Crear, editar y subir versiones con archivo (máximo 50 MB) |
| Evaluaciones | Crear y editar; intentos usados y disponibles; Iniciar o Reanudar |
| Examen | Copia de preguntas por intento (D8), un solo intento abierto (D9), límite de intentos, cierre de vencidos |
| Banco de preguntas | Filtro por evaluación y texto; crear y editar preguntas (opciones una por línea) |
| Reportes | Barras en CSS (sin Chart.js) y exportación de intentos |
| Usuarios | Búsqueda, alta, activar y desactivar |
| Auditoría | Últimos 100, 250 o 500 registros, en hora de Lima |
| Respaldos | Descargar y **restaurar** (pide escribir REEMPLAZAR; se niega si ya hay avance o intentos) |
| Configuración | Teoría y el aviso de que la infraestructura se configura en el servidor |
| Teoría de cada sección | «Editar contenido» abre un editor dentro de CICC: título, introducción y bloques que se agregan, quitan y reordenan |

Los intentos vencidos se cierran al abrirlos, al guardar o al reanudar. Para cerrarlos también sin que nadie entre, programa en el servidor `python manage.py close_expired_attempts` cada 5 minutos (en Java lo hacía una tarea programada).

## Lo que se conserva de Django

- El **administrador de Django** (`/admin/`), con las restricciones de Rafael: intentos, avance, auditoría, claves e imágenes cifradas son de solo lectura. Solo el Administrador debería usarlo; las tareas diarias tienen su pantalla.
- Las redirecciones de las direcciones antiguas de los cursos (`/qa/...`).
- `import_docs`, `export_migration`, `load_courses`, `load_pages`, `bootstrap_roles` y `seed_demo`.

## Pendiente

- **Traducción al inglés de todas las pantallas.** Ya están el marco, el inicio de sesión, la vista general, cuenta, usuarios, roles y el editor de teoría. Las demás pantallas siguen con textos fijos en español; se traducen agregando claves en `hub/translations/*.json` y usando `{% t %}`.
- **Editar los permisos de cada rol desde CICC.** Hoy se hace en el administrador de Django (Roles y permisos tiene el enlace).
- **Archivar o borrar contenido desde CICC** (preguntas, recursos, lecciones). Hoy solo desde el administrador.
- **Anular un intento** con registro en la auditoría.
- Revisar en un navegador real el tema oscuro y el celular (390 px), que solo se probaron con el cliente de pruebas de Django.

## Migraciones nuevas

| Migración | Qué hace | Reversible |
|---|---|---|
| 0016_login_failure | Tabla de bloqueos de inicio de sesión | Sí |
| 0017_learning_path_topic | Campo `topic` en las rutas y tema de los tres cursos oficiales | Sí |
| 0018_attempt_snapshot_and_limit | `max_attempts`, `snapshot` y un intento abierto por persona y evaluación. Antes de la restricción cierra los intentos abiertos duplicados, dejando el más reciente | Sí (los duplicados cerrados no se reabren) |
