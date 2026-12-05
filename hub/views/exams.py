"""Evaluaciones: inicio, examen, guardado, calificación y resultados."""

import json
from datetime import timedelta

from django.contrib.auth.decorators import login_required
from django.db import IntegrityError, transaction
from django.db.models import Count
from django.http import HttpResponse, JsonResponse
from django.shortcuts import get_object_or_404, redirect, render
from django.utils import timezone
from django.views.decorators.http import require_POST

from ..models import Assessment, Attempt
from .common import ctx, log


def assessments(request, section):
    """Catálogo con intentos usados y disponibles, intento abierto y si la persona aprobó."""
    catalog = list(Assessment.objects.annotate(question_count=Count('questions')).order_by('pk'))
    mine = Attempt.objects.filter(user=request.user).select_related('assessment')
    for assessment in catalog:
        own = [a for a in mine if a.assessment_id == assessment.pk]
        finished = [a for a in own if a.finished]
        assessment.attempts_used = len(finished)
        assessment.attempts_left = (
            max(0, assessment.max_attempts - len(finished)) if assessment.max_attempts else None
        )
        assessment.open_attempt = next((a for a in own if not a.finished), None)
        assessment.passed = any(a.passed for a in finished)
        assessment.can_start = assessment.question_count > 0 and (
            assessment.open_attempt is not None or assessment.allows_another_attempt(len(finished))
        )
    return 'pages/assessments.html', {
        'assessments': catalog,
        'can_add_assessment': request.user.has_perm('hub.add_assessment'),
        'can_change_assessment': request.user.has_perm('hub.change_assessment'),
    }


def attempt_history(request, section):
    """Sección «Mis resultados»: intentos finalizados de la persona."""
    return 'pages/results.html', {
        'attempts': Attempt.objects.filter(user=request.user, finished=True).select_related(
            'assessment'
        )
    }


@login_required
@require_POST
def start(request, pk):
    a = get_object_or_404(Assessment, pk=pk)
    questions = list(a.questions.order_by('pk'))
    if not questions:
        return HttpResponse('Evaluación sin preguntas', status=400)
    with transaction.atomic():
        active = (
            Attempt.objects.select_for_update()
            .filter(user=request.user, assessment=a, finished=False)
            .first()
        )
        if active and timezone.now() >= active.deadline:
            grade(active)
            active = None
        if not active:
            used = Attempt.objects.filter(user=request.user, assessment=a, finished=True).count()
            if not a.allows_another_attempt(used):
                return HttpResponse('Ya usaste todos los intentos de esta evaluación', status=403)
            try:
                with transaction.atomic():
                    active = Attempt.objects.create(
                        user=request.user,
                        assessment=a,
                        deadline=timezone.now() + timedelta(minutes=a.minutes),
                        # Copia de las preguntas (D8): editar el banco no cambia este intento.
                        snapshot=[
                            {
                                'id': q.pk,
                                'text': q.text,
                                'options': list(q.options),
                                'correct': q.correct,
                                'explanation': q.explanation,
                            }
                            for q in questions
                        ],
                    )
            except IntegrityError:
                # Otro pedido simultáneo abrió el intento: se usa ese (D9).
                active = Attempt.objects.get(user=request.user, assessment=a, finished=False)
            else:
                log(request.user, f'Inicio evaluación {a.pk}')
    return redirect('exam', pk=active.pk)


@login_required
def exam(request, pk):
    a = get_object_or_404(Attempt, pk=pk, user=request.user)
    if not a.finished and timezone.now() >= a.deadline:
        # Consultar un intento vencido también lo cierra y lo califica.
        with transaction.atomic():
            a = Attempt.objects.select_for_update().get(pk=a.pk)
            if not a.finished:
                grade(a)
    if a.finished:
        return redirect('results', pk=a.pk)
    return render(
        request,
        'exam.html',
        ctx(
            request,
            'assessments',
            attempt=a,
            exam_questions=a.questions(),
            deadline=a.deadline.isoformat(),
        ),
    )


def grade(a):
    """Nota en porcentaje con un decimal; las preguntas sin responder cuentan como error."""
    questions = a.questions()
    a.score = (
        round(
            100 * sum(a.answers.get(str(q.pk)) == q.correct for q in questions) / len(questions), 1
        )
        if questions
        else 0
    )
    a.finished = True
    a.save()


@login_required
@require_POST
@transaction.atomic
def save(request, pk):
    a = get_object_or_404(Attempt.objects.select_for_update(), pk=pk, user=request.user)
    if a.finished:
        return JsonResponse({'error': 'Intento cerrado'}, status=409)
    if timezone.now() >= a.deadline:
        grade(a)
        return JsonResponse({'expired': True}, status=409)
    try:
        data = json.loads(request.body)
        qs = {str(q.pk): q for q in a.questions()}
        if not isinstance(data, dict) or any(
            k not in qs or type(v) is not int or not 0 <= v < len(qs[k].options)
            for k, v in data.items()
        ):
            raise ValueError
    except (ValueError, TypeError):
        return JsonResponse({'error': 'Respuestas inválidas'}, status=400)
    a.answers = data
    a.save()
    return JsonResponse({'saved': True, 'at': timezone.now().isoformat()})


@login_required
@require_POST
@transaction.atomic
def finish(request, pk):
    a = get_object_or_404(Attempt.objects.select_for_update(), pk=pk, user=request.user)
    if not a.finished:
        grade(a)
        log(request.user, f'Finaliza evaluación {a.pk}: {a.score}%')
    return redirect('results', pk=a.pk)


@login_required
def results(request, pk):
    a = get_object_or_404(Attempt, pk=pk, user=request.user, finished=True)
    rows = [(q, a.answers.get(str(q.pk)), q.options[q.correct]) for q in a.questions()]
    return render(request, 'result.html', ctx(request, 'results', attempt=a, rows=rows))


def close_expired_attempts():
    """Cierra y califica los intentos vencidos. Lo usa el comando close_expired_attempts."""
    closed = 0
    for pk in Attempt.objects.filter(finished=False, deadline__lte=timezone.now()).values_list(
        'pk', flat=True
    ):
        with transaction.atomic():
            attempt = Attempt.objects.select_for_update().get(pk=pk)
            if not attempt.finished:
                grade(attempt)
                closed += 1
    return closed
