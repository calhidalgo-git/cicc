"""Editor de la teoría de cada sección dentro de CICC (en la versión Angular, «Editar contenido»).

Antes se editaba solo en el administrador de Django; el administrador sigue disponible. Título,
introducción y bloques se escriben en HTML; el modelo los limpia al guardar.
"""

from django import forms
from django.contrib.auth.decorators import permission_required
from django.db import transaction
from django.forms import inlineformset_factory
from django.http import Http404
from django.shortcuts import redirect, render

from ..models import SectionBlock, SectionPage
from ..permissions import TITLES
from .common import ctx, log


class SectionPageForm(forms.ModelForm):
    class Meta:
        model = SectionPage
        fields = ['title', 'intro_html']
        widgets = {
            'title': forms.TextInput(attrs={'class': 'input'}),
            'intro_html': forms.Textarea(attrs={'rows': 6}),
        }


BlockFormSet = inlineformset_factory(
    SectionPage,
    SectionBlock,
    fields=['position', 'title', 'body_html'],
    extra=0,
    can_delete=True,
    widgets={
        'position': forms.HiddenInput(attrs={'data-position': ''}),
        'title': forms.TextInput(attrs={'class': 'input'}),
        'body_html': forms.Textarea(attrs={'rows': 8}),
    },
)


@permission_required('hub.change_sectionpage', raise_exception=True)
def edit_section(request, section):
    if section not in TITLES:
        raise Http404
    page, _ = SectionPage.objects.get_or_create(slug=section, defaults={'title': TITLES[section]})
    if request.method == 'POST':
        form = SectionPageForm(request.POST, instance=page)
        blocks = BlockFormSet(request.POST, instance=page, prefix='blocks')
        if form.is_valid() and blocks.is_valid():
            with transaction.atomic():
                page = form.save(commit=False)
                page.origin = 'admin'
                page.updated_by = request.user
                page.save()
                blocks.save()
                # Posiciones seguidas desde 1, en el orden que dejó la persona.
                for number, block in enumerate(page.blocks.order_by('position', 'id'), start=1):
                    if block.position != number:
                        SectionBlock.objects.filter(pk=block.pk).update(position=number)
                log(request.user, f'Edición de teoría: {section}')
            return redirect('page', section=section)
    else:
        form = SectionPageForm(instance=page)
        blocks = BlockFormSet(instance=page, prefix='blocks')
    return render(
        request,
        'content/edit_section.html',
        ctx(request, section, form=form, blocks=blocks, page=page),
    )
