"""Edición dentro de CICC, sin pasar por el administrador (pantallas del editor en Angular).

- Recursos: crear, editar y subir versiones con archivo (privado, se descarga autenticado).
- Rutas: crear, editar, asignar su tema de la Biblioteca y agregar o editar lecciones.
- Lecciones: mover a otra ruta.

Cada cambio queda en la auditoría. El HTML se limpia en los modelos al guardar.
"""

from django import forms
from django.contrib.auth.decorators import permission_required
from django.db import transaction
from django.db.models import Max
from django.shortcuts import get_object_or_404, redirect, render
from django.views.decorators.http import require_POST

from ..catalog import MODULES
from ..models import LearningPath, Lesson, Resource, ResourceVersion
from ..services.topics import TOPICS
from .common import ctx, log

MAX_UPLOAD_BYTES = 50 * 1024 * 1024
KIND_CHOICES = [
    ('Documento', 'Documento'),
    ('Video', 'Video'),
    ('Enlace', 'Enlace'),
    *MODULES.items(),
]
TOPIC_CHOICES = [('', 'Sin tema'), *TOPICS.items()]


def styled(form):
    for field in form.fields.values():
        widget = field.widget
        if isinstance(widget, (forms.TextInput, forms.URLInput, forms.Select, forms.NumberInput)):
            widget.attrs.setdefault('class', 'input')
    return form


class ResourceForm(forms.ModelForm):
    kind = forms.ChoiceField(choices=KIND_CHOICES, label='Tipo')

    class Meta:
        model = Resource
        fields = ['title', 'area', 'kind', 'description', 'url', 'published', 'learning_path']
        labels = {
            'title': 'Título',
            'area': 'Área',
            'description': 'Descripción',
            'url': 'Dirección externa (opcional)',
            'published': 'Publicado',
            'learning_path': 'Abre la ruta de aprendizaje (opcional)',
        }
        widgets = {'description': forms.Textarea(attrs={'rows': 5})}

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        styled(self)


class VersionForm(forms.ModelForm):
    class Meta:
        model = ResourceVersion
        fields = ['notes', 'file']
        labels = {'notes': 'Notas de la versión', 'file': 'Archivo (opcional)'}
        widgets = {'notes': forms.Textarea(attrs={'rows': 3})}

    def clean_file(self):
        upload = self.cleaned_data.get('file')
        if upload and upload.size > MAX_UPLOAD_BYTES:
            raise forms.ValidationError('El archivo supera el máximo de 50 MB.')
        return upload


class PathForm(forms.ModelForm):
    topic = forms.ChoiceField(choices=TOPIC_CHOICES, required=False, label='Tema de la Biblioteca')

    class Meta:
        model = LearningPath
        fields = ['title', 'area', 'description', 'intro_html', 'position', 'topic']
        labels = {
            'title': 'Título',
            'area': 'Área',
            'description': 'Descripción',
            'intro_html': 'Introducción (HTML)',
            'position': 'Orden en el catálogo',
        }
        widgets = {
            'description': forms.Textarea(attrs={'rows': 3}),
            'intro_html': forms.Textarea(attrs={'rows': 8}),
            'area': forms.Select(
                choices=[(a, a) for a in ('Mainframe', 'Distribuido', 'Transversal')]
            ),
        }

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        styled(self)


class LessonForm(forms.ModelForm):
    class Meta:
        model = Lesson
        fields = ['title', 'position', 'body_html']
        labels = {'title': 'Título', 'position': 'Posición', 'body_html': 'Contenido (HTML)'}
        widgets = {'body_html': forms.Textarea(attrs={'rows': 16})}

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        styled(self)

    def clean_position(self):
        position = self.cleaned_data['position']
        path = self.instance.path if self.instance.path_id else None
        if path and path.lessons.exclude(pk=self.instance.pk).filter(position=position).exists():
            raise forms.ValidationError('Esa posición ya la usa otra lección de esta ruta.')
        return position


class MoveLessonForm(forms.Form):
    path = forms.ModelChoiceField(
        queryset=LearningPath.objects.all(),
        label='Mover a la ruta',
        widget=forms.Select(attrs={'class': 'input'}),
    )


def form_page(request, section, title, form, back_url, submit, extra=None, multipart=False):
    context = ctx(
        request,
        section,
        form=form,
        back_url=back_url,
        submit=submit,
        multipart=multipart,
        **(extra or {}),
    )
    context['title'] = title
    return render(request, 'editorial/form.html', context)


# --- Recursos ------------------------------------------------------------------------------


@permission_required('hub.add_resource', raise_exception=True)
def new_resource(request):
    form = ResourceForm(request.POST or None)
    if request.method == 'POST' and form.is_valid():
        resource = form.save()
        log(request.user, f'Alta de recurso {resource.pk}: {resource.title}')
        return redirect('resource', pk=resource.pk)
    return form_page(request, 'library', 'Nuevo recurso', form, '/p/library/', 'Crear recurso')


@permission_required('hub.change_resource', raise_exception=True)
def edit_resource(request, pk):
    resource = get_object_or_404(Resource, pk=pk)
    form = ResourceForm(request.POST or None, instance=resource)
    if request.method == 'POST' and form.is_valid():
        form.save()
        log(request.user, f'Edición de recurso {resource.pk}')
        return (
            redirect('resource', pk=resource.pk)
            if resource.published
            else redirect('page', section='library')
        )
    return form_page(
        request, 'library', f'Editar: {resource.title}', form, f'/resource/{pk}/', 'Guardar'
    )


@permission_required('hub.add_resourceversion', raise_exception=True)
def new_version(request, pk):
    resource = get_object_or_404(Resource, pk=pk)
    form = VersionForm(request.POST or None, request.FILES or None)
    if request.method == 'POST' and form.is_valid():
        with transaction.atomic():
            last = Resource.objects.select_for_update().filter(pk=pk).first()
            number = (last.versions.aggregate(top=Max('number'))['top'] or 0) + 1
            version = form.save(commit=False)
            version.resource = resource
            version.number = number
            version.save()
            log(request.user, f'Nueva versión {number} del recurso {resource.pk}')
        return redirect('resource', pk=resource.pk)
    return form_page(
        request,
        'library',
        f'Nueva versión: {resource.title}',
        form,
        f'/resource/{pk}/',
        'Subir versión',
        multipart=True,
    )


# --- Rutas y lecciones ---------------------------------------------------------------------


@permission_required('hub.add_learningpath', raise_exception=True)
def new_path(request):
    form = PathForm(request.POST or None)
    if request.method == 'POST' and form.is_valid():
        path = form.save()
        log(request.user, f'Alta de ruta {path.slug}')
        return redirect('path_detail', slug=path.slug)
    return form_page(request, 'paths', 'Nueva ruta de aprendizaje', form, '/p/paths/', 'Crear ruta')


@permission_required('hub.change_learningpath', raise_exception=True)
def edit_path(request, slug):
    path = get_object_or_404(LearningPath, slug=slug)
    form = PathForm(request.POST or None, instance=path)
    if request.method == 'POST' and form.is_valid():
        form.save()
        log(request.user, f'Edición de ruta {path.slug}')
        return redirect('path_detail', slug=path.slug)
    return form_page(request, 'paths', f'Editar: {path.title}', form, f'/rutas/{slug}/', 'Guardar')


@permission_required('hub.change_learningpath', raise_exception=True)
@require_POST
def set_path_topic(request, slug):
    path = get_object_or_404(LearningPath, slug=slug)
    topic = request.POST.get('topic', '')
    if topic in dict(TOPIC_CHOICES) and topic != path.topic:
        LearningPath.objects.filter(pk=path.pk).update(topic=topic)
        log(request.user, f'Tema de la ruta {path.slug}: {topic or "sin tema"}')
    return redirect('path_detail', slug=path.slug)


@permission_required('hub.add_lesson', raise_exception=True)
def new_lesson(request, slug):
    path = get_object_or_404(LearningPath, slug=slug)
    following = (path.lessons.aggregate(top=Max('position'))['top'] or 0) + 1
    form = LessonForm(
        request.POST or None, instance=Lesson(path=path), initial={'position': following}
    )
    if request.method == 'POST' and form.is_valid():
        lesson = form.save()
        log(request.user, f'Alta de lección {lesson.pk} en la ruta {path.slug}')
        return redirect('lesson_detail', slug=path.slug, position=lesson.position)
    return form_page(
        request, 'paths', f'Nueva lección: {path.title}', form, f'/rutas/{slug}/', 'Crear lección'
    )


@permission_required('hub.change_lesson', raise_exception=True)
def edit_lesson(request, pk):
    lesson = get_object_or_404(Lesson.objects.select_related('path'), pk=pk)
    form = LessonForm(request.POST or None, instance=lesson)
    move = MoveLessonForm(initial={'path': lesson.path})
    if request.method == 'POST' and form.is_valid():
        lesson = form.save()
        log(request.user, f'Edición de lección {lesson.pk}')
        return redirect('lesson_detail', slug=lesson.path.slug, position=lesson.position)
    return form_page(
        request,
        'paths',
        f'Editar lección: {lesson.title}',
        form,
        f'/rutas/{lesson.path.slug}/{lesson.position}/',
        'Guardar',
        extra={'move_form': move, 'lesson': lesson},
    )


@permission_required('hub.change_lesson', raise_exception=True)
@require_POST
def move_lesson(request, pk):
    """Mueve la lección al final de otra ruta. Su avance se conserva (es la misma lección)."""
    lesson = get_object_or_404(Lesson.objects.select_related('path'), pk=pk)
    form = MoveLessonForm(request.POST)
    if form.is_valid() and form.cleaned_data['path'] != lesson.path:
        target = form.cleaned_data['path']
        with transaction.atomic():
            LearningPath.objects.select_for_update().filter(pk=target.pk).first()
            position = (target.lessons.aggregate(top=Max('position'))['top'] or 0) + 1
            source = lesson.path.slug
            Lesson.objects.filter(pk=lesson.pk).update(path=target, position=position)
            log(request.user, f'Lección {lesson.pk} movida de {source} a {target.slug}')
        return redirect('lesson_detail', slug=target.slug, position=position)
    return redirect('edit_lesson', pk=lesson.pk)
