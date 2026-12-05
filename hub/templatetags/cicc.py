"""Etiquetas de plantilla de la interfaz: traducción de textos."""

import re

from django import template
from django.utils.html import escape, format_html
from django.utils.safestring import mark_safe

from hub.services.i18n import translate

register = template.Library()


@register.simple_tag(takes_context=True)
def t(context, key, **params):
    """``{% t 'shell.search' %}`` o ``{% t 'iam.sign-in.error.locked' minutes=15 %}``."""
    return translate(key, context.get('lang', 'es'), **params)


@register.filter
def highlight(text, query):
    """Marca con <mark> cada aparición de ``query`` en ``text`` (sin distinguir mayúsculas).

    El texto se escapa antes de marcarlo, así que no se puede inyectar HTML.
    """
    text = '' if text is None else str(text)
    query = (query or '').strip()
    if not query:
        return text
    pattern = re.compile(re.escape(query), re.IGNORECASE)
    parts = []
    last = 0
    for match in pattern.finditer(text):
        parts.append(escape(text[last : match.start()]))
        parts.append(format_html('<mark>{}</mark>', match.group(0)))
        last = match.end()
    parts.append(escape(text[last:]))
    return mark_safe(''.join(str(part) for part in parts))
