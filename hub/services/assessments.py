"""Evaluaciones oficiales: lectura de hub/content/assessments/ y carga en la base."""

import json
from pathlib import Path

from django.core.exceptions import ValidationError
from django.db import transaction

from ..models import Assessment, Question

ASSESSMENTS_DIR = Path(__file__).resolve().parent.parent / 'content' / 'assessments'


def read_assessments(folder=ASSESSMENTS_DIR):
    """Lee cada archivo JSON de la carpeta, en orden alfabético."""
    items = []
    for file in sorted(Path(folder).glob('*.json')):
        with file.open(encoding='utf-8-sig') as handle:
            items.append(json.load(handle))
    return items


def _build(assessment, data):
    """Arma las preguntas sin guardarlas y valida cada una con Question.clean()."""
    questions = []
    for position, item in enumerate(data['questions'], 1):
        question = Question(
            assessment=assessment,
            text=item['text'],
            options=item['options'],
            correct=item['correct'],
            explanation=item['explanation'],
        )
        try:
            question.full_clean(exclude=['assessment'])
        except ValidationError as error:
            raise ValidationError(
                f'«{data["title"]}», pregunta {position}: {error.messages}'
            ) from error
        questions.append(question)
    return questions


@transaction.atomic
def load_assessments(folder=ASSESSMENTS_DIR):
    """Crea las evaluaciones que falten. Una evaluación que ya tiene preguntas no se toca,
    porque sus intentos guardan las respuestas por pregunta."""
    summary = {'created': 0, 'questions': 0, 'skipped': []}
    for data in read_assessments(folder):
        assessment, created = Assessment.objects.get_or_create(
            title=data['title'],
            defaults={
                'area': data['area'],
                'minutes': data['minutes'],
                'pass_score': data['pass_score'],
            },
        )
        if not created and assessment.questions.exists():
            summary['skipped'].append(assessment.title)
            continue
        if created:
            assessment.full_clean()
            summary['created'] += 1
        questions = _build(assessment, data)
        Question.objects.bulk_create(questions)
        summary['questions'] += len(questions)
    return summary
