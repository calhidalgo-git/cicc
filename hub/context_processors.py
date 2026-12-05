from django.conf import settings

from .models import Assessment
from .permissions import PARENTS, menu
from .services.i18n import LANGUAGES, request_language


def cicc(request):
    """Datos de configuración que necesitan todas las plantillas."""
    user = getattr(request, 'user', None)
    authenticated = bool(user and user.is_authenticated)
    return {
        'cicc_demo': settings.CICC_DEMO,
        # Se evalúa solo si la plantilla lo usa.
        'nav_assessment_count': Assessment.objects.count,
        'lang': request_language(request),
        'languages': LANGUAGES,
        # Menú lateral agrupado (se calcula solo si la plantilla lo usa).
        'menu': (lambda: menu(user)) if authenticated else [],
        'nav_parents': PARENTS,
        'user_roles': (lambda: [group.name for group in user.groups.all()])
        if authenticated
        else [],
    }
