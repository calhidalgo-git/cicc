"""Secciones /p/<sección>/: un despachador y una función por sección.

Cada función devuelve (plantilla, contexto) y consulta solo lo que usa su plantilla.
"""

from django.contrib.auth.decorators import login_required
from django.contrib.auth.models import Group, User
from django.db.models import Count, F, Prefetch, Q
from django.http import Http404, HttpResponse
from django.shortcuts import render
from django.utils import timezone

from ..catalog import MODULES
from ..models import (
    Assessment,
    Attempt,
    Audit,
    LearningPath,
    Progress,
    Question,
    Resource,
)
from ..permissions import TITLES, allowed
from ..services.pages import section_theory
from ..services.topics import topics_with_progress
from . import exams, learning, library
from .common import ctx


def dashboard(request, section):
    published = Resource.objects.filter(published=True)
    # Total de recursos (publicados o no, como antes) y áreas con recursos publicados, en una sola
    # consulta agrupada por área. Se cuentan las tres áreas: Mainframe, Distribuido y Transversal
    # (decisión de Carlos, 22-11-2026).
    by_area = {
        row['area']: row
        for row in Resource.objects.values('area').annotate(
            total=Count('pk'), published_total=Count('pk', filter=Q(published=True))
        )
    }
    area_order = [value for value, _label in Resource._meta.get_field('area').choices]
    areas = [
        area
        for area in area_order + sorted(set(by_area) - set(area_order))
        if area in by_area and by_area[area]['published_total']
    ]
    paths = list(
        LearningPath.objects.annotate(lesson_count=Count('lessons')).order_by('position', 'id')
    )
    assessments = list(
        Assessment.objects.annotate(question_count=Count('questions')).order_by('pk')
    )
    passed = set(
        Attempt.objects.filter(
            user=request.user, finished=True, score__gte=F('assessment__pass_score')
        ).values_list('assessment_id', flat=True)
    )
    # El próximo desafío es la primera evaluación que la persona no ha aprobado (o la primera).
    recommended = next(
        (a for a in assessments if a.pk not in passed), assessments[0] if assessments else None
    )
    lesson_count = sum(path.lesson_count for path in paths)
    progress_count = Progress.objects.filter(user=request.user).count()
    hour = timezone.localtime().hour
    greeting = 'morning' if 5 <= hour < 12 else 'afternoon' if 12 <= hour < 19 else 'evening'
    return 'pages/dashboard.html', {
        'greeting_key': f'overview.greeting.{greeting}',
        'progress_percent': round(100 * progress_count / lesson_count) if lesson_count else 0,
        'resources': published.select_related('learning_path'),
        'resource_count': sum(row['total'] for row in by_area.values()),
        'progress_count': progress_count,
        'assessment_count': len(assessments),
        # Toda lección pertenece a una ruta: el total sale de las rutas ya cargadas.
        'lesson_count': lesson_count,
        # Áreas distintas con recursos publicados, incluida Transversal, y sus nombres.
        'area_count': len(areas),
        'area_names': areas,
        'recommended': recommended,
        'paths': paths,
        # La insignia del menú usa el mismo número, sin otra consulta.
        'nav_assessment_count': len(assessments),
    }


def questions(request, section):
    """Banco de preguntas con filtro por evaluación y texto."""
    bank = Question.objects.select_related('assessment').order_by('assessment_id', 'pk')
    query = request.GET.get('q', '').strip()
    chosen = request.GET.get('evaluacion', '')
    if query:
        bank = bank.filter(Q(text__icontains=query) | Q(explanation__icontains=query))
    if chosen.isdigit():
        bank = bank.filter(assessment_id=int(chosen))
    return 'pages/questions.html', {
        'questions': bank,
        'question_query': query,
        'chosen_assessment': chosen,
        'all_assessments': Assessment.objects.order_by('pk'),
    }


def reports(request, section):
    """Resumen con barras en CSS (sin librerías de gráficos), como la versión Angular."""
    published = Resource.objects.filter(published=True)
    by_area = {
        row['area']: row['total'] for row in published.values('area').annotate(total=Count('pk'))
    }
    top = max(by_area.values(), default=0)
    area_bars = [
        {
            'label': area,
            'value': by_area.get(area, 0),
            'percent': round(100 * by_area.get(area, 0) / top) if top else 0,
        }
        for area in ('Mainframe', 'Distribuido', 'Transversal')
    ]
    # Solo los campos necesarios: una consulta para evaluaciones y otra para intentos.
    assessments = list(Assessment.objects.order_by('pk').values('pk', 'title', 'pass_score'))
    pass_scores = {item['pk']: item['pass_score'] for item in assessments}
    finished = list(Attempt.objects.filter(finished=True).values('assessment_id', 'score'))
    assessment_rows = []
    for assessment in assessments:
        own = [a['score'] for a in finished if a['assessment_id'] == assessment['pk']]
        passed = sum(score >= assessment['pass_score'] for score in own)
        assessment_rows.append(
            {
                'title': assessment['title'],
                'attempts': len(own),
                'average': round(sum(own) / len(own), 1) if own else 0,
                'pass_rate': round(100 * passed / len(own)) if own else 0,
            }
        )
    total_finished = len(finished)
    total_passed = sum(a['score'] >= pass_scores[a['assessment_id']] for a in finished)
    return 'pages/reports.html', {
        'resource_count': Resource.objects.count(),
        'assessment_count': len(assessments),
        'users': User.objects.all(),
        'attempt_count': total_finished,
        'pass_rate': round(100 * total_passed / total_finished) if total_finished else 0,
        'area_bars': area_bars,
        'assessment_rows': assessment_rows,
        'chart_data': [by_area.get('Mainframe', 0), by_area.get('Distribuido', 0)],
    }


def users(request, section):
    # Los grupos se precargan en el mismo orden que usaba groups.first (por pk).
    groups = Prefetch('groups', queryset=Group.objects.order_by('pk'))
    people = User.objects.prefetch_related(groups).order_by('username')
    query = request.GET.get('q', '').strip()
    if query:
        people = people.filter(
            Q(username__icontains=query)
            | Q(first_name__icontains=query)
            | Q(last_name__icontains=query)
        )
    return 'pages/users.html', {
        'users': people,
        'user_query': query,
        'can_add_user': request.user.has_perm('auth.add_user'),
        'can_change_user': request.user.has_perm('auth.change_user'),
    }


def roles(request, section):
    return 'pages/roles.html', {
        'roles': Group.objects.prefetch_related('permissions__content_type')
    }


AUDIT_LIMITS = (100, 250, 500)


def audit(request, section):
    """Últimos 100, 250 o 500 registros, en hora de Lima (TIME_ZONE)."""
    try:
        limit = int(request.GET.get('limite', AUDIT_LIMITS[0]))
    except ValueError:
        limit = AUDIT_LIMITS[0]
    if limit not in AUDIT_LIMITS:
        limit = AUDIT_LIMITS[0]
    return 'pages/audit.html', {
        'audits': Audit.objects.select_related('user').order_by('-created')[:limit],
        'audit_limit': limit,
        'audit_limits': AUDIT_LIMITS,
    }


def static_section(request, section):
    """Secciones sin datos propios: mapa de componentes, configuración y respaldos."""
    return f'pages/{section}.html', {}


def components(request, section):
    """Mapa de componentes: también es un tema de la Biblioteca, con sus cursos."""
    topic = next(t for t in topics_with_progress(request.user) if t['slug'] == section)
    return 'pages/components.html', {'topic': topic}


SECTIONS = {
    'dashboard': dashboard,
    'library': library.resource_list,
    'videos': library.resource_list,
    'links': library.resource_list,
    **dict.fromkeys(MODULES, library.resource_list),
    'search': library.resource_list,
    'components': components,
    'paths': learning.paths,
    'lessons': learning.lessons,
    'assessments': exams.assessments,
    'results': exams.attempt_history,
    'questions': questions,
    'reports': reports,
    'users': users,
    'roles': roles,
    'settings': static_section,
    'audit': audit,
    'backups': static_section,
}


@login_required
def page(request, section='dashboard'):
    if section not in TITLES:
        raise Http404
    if not allowed(request.user, section):
        return HttpResponse('Acceso restringido por tu rol', status=403)
    template, extra = SECTIONS[section](request, section)
    # base.html muestra en el buscador global la consulta de la URL, en cualquier sección.
    extra.setdefault('query', request.GET.get('q', ''))
    # Teoría de la sección (T12), que pages/_section.html muestra arriba de su contenido.
    extra['theory'] = section_theory(section)
    extra['can_edit_theory'] = request.user.has_perm('hub.change_sectionpage')
    return render(request, template, ctx(request, section, **extra))
