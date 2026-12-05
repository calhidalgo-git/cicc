"""Menú de secciones y permiso que exige cada una."""

from .catalog import MODULES

NAV = [
    ('dashboard', 'Vista general', '◈'),
    ('library', 'Biblioteca', '▤'),
    ('videos', 'Videoteca', '▷'),
    ('links', 'Enlaces útiles', '↗'),
    ('paths', 'Rutas de aprendizaje', '⌘'),
    ('lessons', 'Mis lecciones', '▧'),
    ('assessments', 'Evaluaciones', '◇'),
    ('results', 'Mis resultados', '✓'),
    ('questions', 'Banco de preguntas', '⊞'),
    ('reports', 'Reportes', '▥'),
    ('users', 'Usuarios', '♧'),
    ('roles', 'Roles y permisos', '⚿'),
    ('settings', 'Configuración', '⚙'),
    ('audit', 'Auditoría', '≡'),
    ('backups', 'Respaldos', '↺'),
]
NAV[1:1] = [(s, t, '▤') for s, t in MODULES.items()] + [
    ('components', 'Mapa de componentes', '⌘'),
    ('search', 'Búsqueda global', '⌕'),
]
GATES = {
    'questions': 'hub.change_question',
    'reports': 'hub.view_reports',
    'users': 'auth.view_user',
    'roles': 'auth.view_group',
    'settings': 'auth.change_group',
    'audit': 'hub.view_audit',
    'backups': 'hub.export_backup',
}
TITLES = {slug: title for slug, title, _ in NAV}


def allowed(user, slug):
    """True si el usuario puede abrir la sección (las que no están en GATES son libres)."""
    return slug not in GATES or user.has_perm(GATES[slug])


def visible_nav(user):
    """Entradas de NAV (slug, etiqueta, icono) que el usuario puede abrir."""
    return [item for item in NAV if allowed(user, item[0])]


# Menú agrupado, como el de la versión Spring Boot y Angular (Sections.java de la rama rafael).
# NAV conserva su orden porque la migración 0009 y sus pruebas dependen de él; el menú lateral se
# arma con estos grupos. Los temas del conocimiento del área y el mapa de componentes cuelgan de
# Biblioteca (decisión de Rafael, 2-12-2026).
MENU_GROUPS = [
    ('start', ['dashboard', 'search']),
    ('learn', ['library', 'videos', 'links', 'paths', 'lessons']),
    ('evaluate', ['assessments', 'results', 'questions']),
    ('manage', ['reports', 'users', 'roles', 'settings', 'audit', 'backups']),
]
MENU_CHILDREN = {'library': [*MODULES, 'components']}
PARENTS = {child: parent for parent, children in MENU_CHILDREN.items() for child in children}


def menu(user):
    """Grupos del menú lateral con las secciones que el usuario puede abrir.

    Devuelve una lista de ``{'key', 'entries'}``; cada entrada es ``{'slug', 'label', 'icon',
    'children'}``. Un grupo sin secciones visibles no aparece.
    """
    icons = {slug: icon for slug, _, icon in NAV}

    def entry(slug):
        return {'slug': slug, 'label': TITLES[slug], 'icon': icons[slug]}

    groups = []
    for key, slugs in MENU_GROUPS:
        entries = []
        for slug in slugs:
            if not allowed(user, slug):
                continue
            item = entry(slug)
            item['children'] = [
                entry(child) for child in MENU_CHILDREN.get(slug, []) if allowed(user, child)
            ]
            entries.append(item)
        if entries:
            groups.append({'key': key, 'entries': entries})
    return groups
