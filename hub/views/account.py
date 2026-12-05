"""Cuenta: inicio de sesión con bloqueo, cambio de contraseña propio e idioma de la interfaz."""

from django.contrib.auth import update_session_auth_hash
from django.contrib.auth import views as auth_views
from django.contrib.auth.decorators import login_required
from django.contrib.auth.forms import AuthenticationForm, PasswordChangeForm
from django.core.exceptions import ValidationError
from django.shortcuts import redirect, render
from django.utils.http import url_has_allowed_host_and_scheme
from django.views.decorators.http import require_POST

from ..services.i18n import COOKIE_NAME, LANGUAGES, request_language, translate
from ..services.security import (
    audit,
    clear_failures,
    client_address,
    locked_minutes,
    register_failure,
)
from .common import ctx


class SignInForm(AuthenticationForm):
    """Formulario de Django con el bloqueo por usuario y dirección y mensajes sin distinciones."""

    def _message(self, key, **params):
        return translate(f'iam.sign-in.error.{key}', request_language(self.request), **params)

    def clean(self):
        username = self.cleaned_data.get('username')
        password = self.cleaned_data.get('password')
        address = client_address(self.request)
        if username:
            minutes = locked_minutes(username, address)
            if minutes:
                raise ValidationError(self._message('locked', minutes=minutes), code='locked')
        try:
            return super().clean()
        except ValidationError:
            if username and password:
                minutes = register_failure(username, address)
                if minutes:
                    raise ValidationError(
                        self._message('locked', minutes=minutes), code='locked'
                    ) from None
            # Usuario inexistente, contraseña incorrecta y cuenta inactiva: el mismo mensaje.
            raise ValidationError(
                self._message('invalid-credentials'), code='invalid_login'
            ) from None


class SignInView(auth_views.LoginView):
    template_name = 'login.html'
    form_class = SignInForm
    redirect_authenticated_user = True

    def form_valid(self, form):
        response = super().form_valid(form)
        address = client_address(self.request)
        clear_failures(form.get_user().username, address)
        audit(form.get_user(), f'Inicio de sesión correcto desde {address}')
        return response


class SignOutView(auth_views.LogoutView):
    def post(self, request, *args, **kwargs):
        if request.user.is_authenticated:
            audit(request.user, 'Cierre de sesión')
        return super().post(request, *args, **kwargs)


class StyledPasswordChangeForm(PasswordChangeForm):
    """El formulario de Django, con la política de contraseñas a la vista."""

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        for field in self.fields.values():
            field.widget.attrs.setdefault('class', 'input')


@login_required
def change_password(request):
    if request.method == 'POST':
        form = StyledPasswordChangeForm(request.user, request.POST)
        if form.is_valid():
            user = form.save()
            # Mantiene esta sesión abierta y cierra las demás de la misma cuenta.
            update_session_auth_hash(request, user)
            audit(user, 'Cambio de contraseña propio')
            return render(
                request,
                'account/password.html',
                ctx(request, 'password', form=None, done=True, title='Cambiar mi contraseña'),
            )
    else:
        form = StyledPasswordChangeForm(request.user)
    return render(
        request,
        'account/password.html',
        ctx(request, 'password', form=form, done=False, title='Cambiar mi contraseña'),
    )


@require_POST
def set_language(request):
    language = request.POST.get('language', '')
    target = request.POST.get('next', '/')
    if not url_has_allowed_host_and_scheme(
        target, allowed_hosts={request.get_host()}, require_https=request.is_secure()
    ):
        target = '/'
    response = redirect(target)
    if language in LANGUAGES:
        response.set_cookie(
            COOKIE_NAME,
            language,
            max_age=60 * 60 * 24 * 365,
            samesite='Lax',
            secure=request.is_secure(),
        )
    return response


def intro(request):
    """Portada pública previa al inicio de sesión (diseño 08-constelación)."""
    if request.user.is_authenticated:
        return redirect('home')
    return render(request, 'intro.html')


def home(request):
    """La raíz muestra la portada a quien no inició sesión y la vista general a quien sí."""
    if not request.user.is_authenticated:
        return redirect('intro')
    from .pages import page

    return page(request)
