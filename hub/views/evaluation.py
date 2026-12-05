"""Pantallas del evaluador: crear y editar evaluaciones y preguntas (en Angular, F4-10)."""

from django import forms
from django.contrib.auth.decorators import permission_required
from django.shortcuts import get_object_or_404, redirect

from ..models import Assessment, Question
from .common import log
from .editorial import form_page, styled

AREAS = [(a, a) for a in ('Mainframe', 'Distribuido', 'Transversal')]


class AssessmentForm(forms.ModelForm):
    area = forms.ChoiceField(choices=AREAS, label='Área')

    class Meta:
        model = Assessment
        fields = ['title', 'area', 'minutes', 'pass_score', 'max_attempts']
        labels = {
            'title': 'Título',
            'minutes': 'Minutos (1 a 240)',
            'pass_score': 'Nota para aprobar (0 a 100)',
            'max_attempts': 'Intentos permitidos (0 = sin límite)',
        }

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        styled(self)


class QuestionForm(forms.ModelForm):
    """Las opciones se escriben una por línea; la correcta se elige por su número."""

    options_text = forms.CharField(
        label='Opciones (una por línea, mínimo dos)',
        widget=forms.Textarea(attrs={'rows': 5}),
    )
    correct_number = forms.IntegerField(label='Número de la opción correcta', min_value=1)

    class Meta:
        model = Question
        fields = ['assessment', 'text', 'explanation']
        labels = {'assessment': 'Evaluación', 'text': 'Pregunta', 'explanation': 'Explicación'}
        widgets = {
            'text': forms.Textarea(attrs={'rows': 3}),
            'explanation': forms.Textarea(attrs={'rows': 3}),
        }

    field_order = ['assessment', 'text', 'options_text', 'correct_number', 'explanation']

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        if self.instance.pk:
            self.initial['options_text'] = '\n'.join(self.instance.options)
            self.initial['correct_number'] = self.instance.correct + 1
        styled(self)

    def clean(self):
        data = super().clean()
        options = [line.strip() for line in data.get('options_text', '').splitlines()]
        options = [option for option in options if option]
        if len(options) < 2:
            self.add_error('options_text', 'Escribe al menos dos opciones.')
            return data
        number = data.get('correct_number')
        if number is not None and not 1 <= number <= len(options):
            self.add_error('correct_number', f'Elige un número entre 1 y {len(options)}.')
            return data
        self.instance.options = options
        if number is not None:
            self.instance.correct = number - 1
        return data

    def _post_clean(self):
        # Si las opciones ya tienen errores del formulario, no se valida el modelo: su mensaje
        # sobre la lista JSON no corresponde a ningún campo de esta pantalla.
        if self._errors:
            return
        super()._post_clean()


@permission_required('hub.add_assessment', raise_exception=True)
def new_assessment(request):
    form = AssessmentForm(request.POST or None)
    if request.method == 'POST' and form.is_valid():
        assessment = form.save()
        log(request.user, f'Alta de evaluación {assessment.pk}: {assessment.title}')
        return redirect('page', section='assessments')
    return form_page(
        request, 'assessments', 'Nueva evaluación', form, '/p/assessments/', 'Crear evaluación'
    )


@permission_required('hub.change_assessment', raise_exception=True)
def edit_assessment(request, pk):
    assessment = get_object_or_404(Assessment, pk=pk)
    form = AssessmentForm(request.POST or None, instance=assessment)
    if request.method == 'POST' and form.is_valid():
        form.save()
        log(request.user, f'Edición de evaluación {assessment.pk}')
        return redirect('page', section='assessments')
    return form_page(
        request,
        'assessments',
        f'Editar: {assessment.title}',
        form,
        '/p/assessments/',
        'Guardar',
    )


@permission_required('hub.add_question', raise_exception=True)
def new_question(request):
    initial = {}
    if request.GET.get('evaluacion', '').isdigit():
        initial['assessment'] = int(request.GET['evaluacion'])
    form = QuestionForm(request.POST or None, initial=initial)
    if request.method == 'POST' and form.is_valid():
        question = form.save()
        log(
            request.user,
            f'Alta de pregunta {question.pk} en la evaluación {question.assessment_id}',
        )
        return redirect('page', section='questions')
    return form_page(
        request, 'questions', 'Nueva pregunta', form, '/p/questions/', 'Crear pregunta'
    )


@permission_required('hub.change_question', raise_exception=True)
def edit_question(request, pk):
    question = get_object_or_404(Question, pk=pk)
    form = QuestionForm(request.POST or None, instance=question)
    if request.method == 'POST' and form.is_valid():
        form.save()
        log(request.user, f'Edición de pregunta {question.pk}')
        return redirect('page', section='questions')
    return form_page(
        request,
        'questions',
        f'Editar pregunta {question.pk}',
        form,
        '/p/questions/',
        'Guardar',
    )
