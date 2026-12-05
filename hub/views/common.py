"""Utilidades compartidas por las vistas."""

from ..models import Audit
from ..permissions import PARENTS, TITLES, visible_nav


def log(user, action):
    Audit.objects.create(user=user, action=action)


def ctx(request, section, **extra):
    data = dict(
        nav=visible_nav(request.user),
        section=section,
        # Sección de la que cuelga la actual en el menú (Biblioteca para los temas del área).
        section_parent=PARENTS.get(section, ''),
        title=TITLES.get(section, 'Recurso'),
    )
    # Una vista puede dar su propio título (por ejemplo, las pantallas de cuenta).
    data.update(extra)
    return data
