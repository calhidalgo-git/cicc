"""Textos de la interfaz en español e inglés, con los mismos archivos que usaba Angular.

Los archivos ``hub/translations/es.json`` y ``en.json`` vienen del frontend de la rama rafael
(``frontend/public/i18n``). Las claves son las mismas, con puntos: ``shell.search``. Los parámetros
se escriben como en ngx-translate, ``{{minutes}}``. El contenido (lecciones, teoría, recursos) no
se traduce: solo la interfaz.
"""

import json
import re
from functools import cache
from pathlib import Path

TRANSLATIONS_DIR = Path(__file__).resolve().parent.parent / 'translations'
LANGUAGES = {'es': 'Español', 'en': 'English'}
DEFAULT_LANGUAGE = 'es'
COOKIE_NAME = 'cicc_lang'
PARAM_RE = re.compile(r'\{\{\s*(\w+)\s*\}\}')


@cache
def catalog(language):
    """Diccionario anidado de textos del idioma; vacío si el archivo no existe."""
    path = TRANSLATIONS_DIR / f'{language}.json'
    if not path.exists():
        return {}
    return json.loads(path.read_text(encoding='utf-8'))


def _lookup(data, key):
    for part in key.split('.'):
        if not isinstance(data, dict) or part not in data:
            return None
        data = data[part]
    return data if isinstance(data, str) else None


def translate(key, language=DEFAULT_LANGUAGE, **params):
    """Texto de ``key`` en ``language``; si falta, en español; si tampoco existe, la clave."""
    text = _lookup(catalog(language), key)
    if text is None and language != DEFAULT_LANGUAGE:
        text = _lookup(catalog(DEFAULT_LANGUAGE), key)
    if text is None:
        return key
    return PARAM_RE.sub(lambda match: str(params.get(match.group(1), match.group(0))), text)


def request_language(request):
    """Idioma elegido por la persona (cookie), o español."""
    value = request.COOKIES.get(COOKIE_NAME, '') if request is not None else ''
    return value if value in LANGUAGES else DEFAULT_LANGUAGE
