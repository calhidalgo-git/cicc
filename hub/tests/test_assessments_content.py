"""Prueba de ingreso de practicantes de Control de Calidad (hub/content/assessments/)."""

import json
from io import StringIO

from django.core.exceptions import ValidationError
from django.core.management import call_command
from django.test import TestCase

from ..models import Assessment, Attempt, Question
from ..services.assessments import load_assessments, read_assessments
from .demo import seed_demo
from .temp import temp_folder

TITLE = 'Prueba de ingreso – Practicantes de Control de Calidad'
CODE_TITLE = 'Prueba de código – Practicantes de Control de Calidad'
PASSWORD = 'DemoQA!2026'


def load():
    out = StringIO()
    call_command('load_assessments', stdout=out)
    return out.getvalue()


class InternAssessmentContentTests(TestCase):
    def test_file_has_two_theory_and_eight_practical_questions(self):
        data = next(item for item in read_assessments() if item['title'] == TITLE)
        texts = [question['text'] for question in data['questions']]
        self.assertEqual(len(texts), 10)
        self.assertEqual(sum(text.startswith('Teoría') for text in texts), 2)
        self.assertEqual(sum(text.startswith('Caso práctico') for text in texts), 8)

    def test_covers_every_topic_of_the_area(self):
        data = next(item for item in read_assessments() if item['title'] == TITLE)
        joined = ' '.join(question['text'] for question in data['questions'])
        for topic in [
            'Calidad de software',
            'SQL en Oracle',
            'Java',
            'Bizagi o Visio',
            'Indicadores',
            'ClearQuest',
            'pruebas de rendimiento',
            'pruebas automatizadas',
            'tablas dinámicas',
        ]:
            self.assertIn(topic, joined)

    def test_command_creates_the_assessment_with_valid_questions(self):
        # La prueba de ingreso y la prueba de código.
        self.assertIn('Evaluaciones creadas: 2; preguntas creadas: 20', load())
        assessment = Assessment.objects.get(title=TITLE)
        self.assertEqual(assessment.area, 'Transversal')
        self.assertEqual(assessment.minutes, 40)
        self.assertEqual(assessment.pass_score, 70)
        self.assertEqual(assessment.questions.count(), 10)
        for question in assessment.questions.all():
            question.full_clean()
        # Las respuestas correctas no están todas en la misma posición.
        self.assertGreater(len(set(assessment.questions.values_list('correct', flat=True))), 2)

    def test_second_load_does_not_touch_existing_questions(self):
        load()
        question = Question.objects.filter(assessment__title=TITLE).first()
        question.text = 'Texto cambiado por el evaluador'
        question.save()
        output = load()
        self.assertIn('Evaluaciones creadas: 0; preguntas creadas: 0', output)
        self.assertIn('ya tiene preguntas', output)
        self.assertEqual(Question.objects.filter(assessment__title=TITLE).count(), 10)
        question.refresh_from_db()
        self.assertEqual(question.text, 'Texto cambiado por el evaluador')

    def test_invalid_question_is_rejected_without_partial_data(self):
        folder = temp_folder(self)
        data = {
            'title': 'Evaluación con error',
            'area': 'Transversal',
            'minutes': 10,
            'pass_score': 70,
            'questions': [
                {'text': 'Bien', 'options': ['a', 'b'], 'correct': 0, 'explanation': 'x'},
                {'text': 'Mal', 'options': ['a', 'b'], 'correct': 5, 'explanation': 'x'},
            ],
        }
        (folder / 'error.json').write_text(json.dumps(data), encoding='utf-8')
        with self.assertRaises(ValidationError):
            load_assessments(folder)
        self.assertFalse(Assessment.objects.filter(title='Evaluación con error').exists())
        self.assertFalse(Question.objects.filter(text='Bien').exists())


class InternAssessmentExamTests(TestCase):
    @classmethod
    def setUpTestData(cls):
        seed_demo(stdout=StringIO())

    def test_demo_includes_the_assessment(self):
        self.assertEqual(Assessment.objects.get(title=TITLE).questions.count(), 10)

    def test_intern_solves_it_in_the_virtual_classroom(self):
        self.assertTrue(self.client.login(username='ana', password=PASSWORD))
        assessment = Assessment.objects.get(title=TITLE)
        self.assertContains(self.client.get('/p/assessments/'), TITLE)
        self.client.post(f'/exam/{assessment.pk}/start/')
        attempt = Attempt.objects.get(user__username='ana', assessment=assessment)
        response = self.client.get(f'/attempt/{attempt.pk}/')
        self.assertContains(response, 'PREGUNTA 10 DE 10')
        answers = {str(q.pk): q.correct for q in assessment.questions.all()}
        response = self.client.post(
            f'/attempt/{attempt.pk}/save/', json.dumps(answers), content_type='application/json'
        )
        self.assertEqual(response.status_code, 200)
        self.client.post(f'/attempt/{attempt.pk}/finish/')
        attempt.refresh_from_db()
        self.assertTrue(attempt.finished)
        self.assertEqual(attempt.score, 100)


class CodeAssessmentTests(TestCase):
    def test_file_has_five_java_and_five_sql_exercises(self):
        data = next(item for item in read_assessments() if item['title'] == CODE_TITLE)
        texts = [question['text'] for question in data['questions']]
        self.assertEqual(len(texts), 10)
        self.assertEqual(sum(text.startswith('Java') for text in texts), 5)
        self.assertEqual(sum(text.startswith('SQL') for text in texts), 5)

    def test_command_creates_it_with_valid_questions(self):
        load()
        assessment = Assessment.objects.get(title=CODE_TITLE)
        self.assertEqual(assessment.area, 'Transversal')
        self.assertEqual(assessment.minutes, 45)
        self.assertEqual(assessment.pass_score, 70)
        self.assertEqual(assessment.questions.count(), 10)
        for question in assessment.questions.all():
            question.full_clean()
        # Las cuatro posiciones se usan como respuesta correcta.
        self.assertEqual(set(assessment.questions.values_list('correct', flat=True)), {0, 1, 2, 3})


class CodeAssessmentExamTests(TestCase):
    @classmethod
    def setUpTestData(cls):
        seed_demo(stdout=StringIO())

    def test_intern_solves_it_in_the_virtual_classroom(self):
        self.assertTrue(self.client.login(username='ana', password=PASSWORD))
        assessment = Assessment.objects.get(title=CODE_TITLE)
        self.assertContains(self.client.get('/p/assessments/'), CODE_TITLE)
        self.client.post(f'/exam/{assessment.pk}/start/')
        attempt = Attempt.objects.get(user__username='ana', assessment=assessment)
        response = self.client.get(f'/attempt/{attempt.pk}/')
        self.assertContains(response, 'PREGUNTA 10 DE 10')
        answers = {str(q.pk): q.correct for q in assessment.questions.all()}
        response = self.client.post(
            f'/attempt/{attempt.pk}/save/', json.dumps(answers), content_type='application/json'
        )
        self.assertEqual(response.status_code, 200)
        self.client.post(f'/attempt/{attempt.pk}/finish/')
        attempt.refresh_from_db()
        self.assertTrue(attempt.finished)
        self.assertEqual(attempt.score, 100)
