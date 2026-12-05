"""Temas del conocimiento del área como cursos con avance (Biblioteca de la versión Angular)."""

from django.db.models import Count, Q

from ..catalog import MODULES

# Los nueve temas del área y el mapa de componentes cuelgan de Biblioteca.
TOPICS = {**MODULES, 'components': 'Mapa de componentes'}


def percent(done, total):
    return round(100 * done / total) if total else 0


def courses_with_progress(user, paths=None):
    """Rutas con ``lesson_count``, ``done_count`` y ``percent`` de la persona, en dos consultas."""
    from ..models import LearningPath

    paths = LearningPath.objects.all() if paths is None else paths
    paths = paths.annotate(
        lesson_count=Count('lessons', distinct=True),
        done_count=Count(
            'lessons__progress',
            filter=Q(lessons__progress__user=user),
            distinct=True,
        ),
    ).order_by('position', 'id')
    courses = list(paths)
    for course in courses:
        course.percent = percent(course.done_count, course.lesson_count)
    return courses


def topics_with_progress(user):
    """Cada tema con sus cursos, lecciones y avance total. Los temas sin cursos también salen."""
    from ..models import LearningPath

    courses = courses_with_progress(user, LearningPath.objects.exclude(topic=''))
    topics = []
    for slug, label in TOPICS.items():
        own = [course for course in courses if course.topic == slug]
        lessons = sum(course.lesson_count for course in own)
        done = sum(course.done_count for course in own)
        topics.append(
            {
                'slug': slug,
                'label': label,
                'courses': own,
                'lesson_count': lessons,
                'done_count': done,
                'percent': percent(done, lessons),
            }
        )
    return topics
