"""Bloqueo de inicio de sesión y auditoría de acceso, como en la API Java (D14).

- 5 fallos de un mismo usuario desde una misma dirección bloquean ese par 15 minutos (valores en
  ``CICC_LOGIN_MAX_FAILURES`` y ``CICC_LOGIN_LOCK_MINUTES``).
- Durante el bloqueo ni la contraseña correcta deja entrar.
- Usuario inexistente, contraseña incorrecta y cuenta inactiva dan el mismo mensaje; el backend de
  Django ya calcula un hash para el usuario inexistente, así que el tiempo tampoco lo delata.
- Inicio correcto, fallo, bloqueo, cambio de contraseña y activación quedan en la auditoría.
"""

import math
from datetime import timedelta

from django.conf import settings
from django.db import transaction
from django.utils import timezone

from ..models import Audit, LoginFailure

MAX_USERNAME = LoginFailure._meta.get_field('username').max_length
MAX_ADDRESS = LoginFailure._meta.get_field('client_address').max_length


def max_failures():
    return int(getattr(settings, 'CICC_LOGIN_MAX_FAILURES', 5))


def lock_period():
    return timedelta(minutes=int(getattr(settings, 'CICC_LOGIN_LOCK_MINUTES', 15)))


def normalize_username(username):
    return (username or '').strip()[:MAX_USERNAME]


def client_address(request):
    """Dirección del cliente. Detrás del proxy (``CICC_TRUST_PROXY=1``) se usa X-Forwarded-For."""
    address = ''
    if getattr(settings, 'CICC_TRUST_PROXY', False):
        forwarded = request.META.get('HTTP_X_FORWARDED_FOR', '')
        address = forwarded.split(',')[0].strip()
    address = address or request.META.get('REMOTE_ADDR', '')
    return (address.strip() or 'unknown')[:MAX_ADDRESS]


def audit(user, action):
    Audit.objects.create(user=user, action=action[:200])


def minutes_left(locked_until, now=None):
    """Minutos enteros que faltan para el fin del bloqueo, redondeados hacia arriba (mínimo 1)."""
    seconds = (locked_until - (now or timezone.now())).total_seconds()
    return max(1, math.ceil(seconds / 60))


def locked_minutes(username, address):
    """Minutos de bloqueo que quedan para el par, o 0 si no está bloqueado."""
    failure = LoginFailure.objects.filter(
        username=normalize_username(username), client_address=address
    ).first()
    now = timezone.now()
    if failure and failure.locked_until and failure.locked_until > now:
        return minutes_left(failure.locked_until, now)
    return 0


def register_failure(username, address):
    """Suma un fallo. Devuelve los minutos de bloqueo si este fallo bloquea el par, si no 0."""
    username = normalize_username(username)
    now = timezone.now()
    with transaction.atomic():
        failure, _ = LoginFailure.objects.select_for_update().get_or_create(
            username=username, client_address=address
        )
        expired = failure.last_failure_at and now - failure.last_failure_at > lock_period()
        if expired or (failure.locked_until and failure.locked_until <= now):
            failure.failures = 0
            failure.locked_until = None
        failure.failures += 1
        failure.last_failure_at = now
        locked = failure.failures >= max_failures()
        if locked:
            failure.locked_until = now + lock_period()
        failure.save()
    audit(None, f'Inicio de sesión fallido: {username} desde {address}')
    if locked:
        audit(None, f'Inicio de sesión bloqueado: {username} desde {address}')
        return minutes_left(failure.locked_until, now)
    return 0


def clear_failures(username, address=None):
    """Borra los fallos del usuario (de una dirección, o de todas al reactivar la cuenta)."""
    failures = LoginFailure.objects.filter(username=normalize_username(username))
    if address is not None:
        failures = failures.filter(client_address=address)
    failures.delete()
