"""Usuarios: alta con la política de contraseñas a la vista y activar o desactivar cuentas.

Como en la API Java, las cuentas no se borran (se desactivan, para conservar avance, intentos y
auditoría), nadie puede desactivar su propia cuenta y reactivar una cuenta levanta su bloqueo de
inicio de sesión. Todo queda en la auditoría.
"""

import re

from django import forms
from django.contrib.auth.decorators import permission_required
from django.contrib.auth.models import Group, User
from django.contrib.auth.password_validation import (
    password_validators_help_text_html,
    validate_password,
)
from django.core.exceptions import ValidationError
from django.db import transaction
from django.shortcuts import get_object_or_404, redirect, render
from django.views.decorators.http import require_POST

from ..services.i18n import request_language, translate
from ..services.security import audit, clear_failures
from .common import ctx

USERNAME_RE = re.compile(r'^[\w.@+-]{3,50}$')


class NewUserForm(forms.Form):
    username = forms.CharField(max_length=50, widget=forms.TextInput(attrs={'class': 'input'}))
    full_name = forms.CharField(max_length=150, widget=forms.TextInput(attrs={'class': 'input'}))
    password = forms.CharField(
        strip=False, widget=forms.PasswordInput(attrs={'class': 'input', 'autocomplete': 'off'})
    )
    role = forms.ModelChoiceField(
        queryset=Group.objects.order_by('name'), widget=forms.Select(attrs={'class': 'input'})
    )

    def __init__(self, *args, language='es', **kwargs):
        super().__init__(*args, **kwargs)
        self.language = language

    def clean_username(self):
        username = self.cleaned_data['username'].strip()
        if not USERNAME_RE.match(username):
            raise ValidationError(translate('accounts.user-form.username-invalid', self.language))
        if User.objects.filter(username__iexact=username).exists():
            raise ValidationError(translate('accounts.error.username-taken', self.language))
        return username

    def clean(self):
        data = super().clean()
        if data.get('password') and data.get('username'):
            first, _, last = data.get('full_name', '').partition(' ')
            candidate = User(username=data['username'], first_name=first, last_name=last)
            try:
                validate_password(data['password'], candidate)
            except ValidationError as error:
                self.add_error('password', error)
        return data


@permission_required('auth.add_user', raise_exception=True)
def new_user(request):
    language = request_language(request)
    form = NewUserForm(request.POST or None, language=language)
    if request.method == 'POST' and form.is_valid():
        data = form.cleaned_data
        first, _, last = data['full_name'].strip().partition(' ')
        with transaction.atomic():
            user = User.objects.create_user(
                data['username'], password=data['password'], first_name=first, last_name=last
            )
            user.groups.add(data['role'])
            audit(request.user, f'Alta de usuario: {user.username} ({data["role"].name})')
        return redirect('page', section='users')
    return render(
        request,
        'people/new_user.html',
        ctx(
            request,
            'users',
            form=form,
            policy=password_validators_help_text_html(),
        ),
    )


@permission_required('auth.change_user', raise_exception=True)
@require_POST
def set_active(request, pk):
    user = get_object_or_404(User, pk=pk)
    active = request.POST.get('active') == '1'
    if not active and user.pk == request.user.pk:
        return render(
            request,
            'notice.html',
            ctx(
                request,
                'users',
                notice_title='Usuarios',
                message=translate('accounts.error.self-deactivation', request_language(request)),
                back_url='/p/users/',
                back_label='Volver a usuarios →',
            ),
            status=409,
        )
    if user.is_active != active:
        user.is_active = active
        user.save(update_fields=['is_active'])
        if active:
            clear_failures(user.username)
        audit(
            request.user,
            f'{"Activación" if active else "Desactivación"} de la cuenta {user.username}',
        )
    return redirect('page', section='users')
