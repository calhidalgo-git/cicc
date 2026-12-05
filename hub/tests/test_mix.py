"""CICC_MIX: funciones de la versión Spring Boot y Angular (rama rafael) llevadas a Django.

Menú agrupado, bloqueo de inicio de sesión, auditoría de acceso, cambio de contraseña, idioma,
usuarios, editor de teoría, temas de la Biblioteca, edición de rutas y recursos, copia de
preguntas y límite de intentos, Excel seguro, restauración de respaldos, reportes y auditoría.
"""

import io
import json
import zipfile
from datetime import timedelta

from django.contrib.auth.models import Group, User
from django.core.files.uploadedfile import SimpleUploadedFile
from django.test import TestCase, override_settings
from django.utils import timezone

from ..models import (
    Assessment,
    Attempt,
    Audit,
    LearningPath,
    Lesson,
    LoginFailure,
    Progress,
    Resource,
    SectionPage,
)
from ..permissions import menu
from ..services.excel import check_xlsx_archive, safe_cell
from ..templatetags.cicc import highlight
from ..views.management import backup_json
from .demo import seed_demo

PASSWORD = 'DemoQA!2026'


class MixBase(TestCase):
    @classmethod
    def setUpTestData(cls):
        seed_demo()

    def login(self, name):
        self.assertTrue(self.client.login(username=name, password=PASSWORD))


class GroupedMenu(MixBase):
    def test_groups_and_library_children(self):
        admin = User.objects.get(username='admin')
        groups = menu(admin)
        self.assertEqual([g['key'] for g in groups], ['start', 'learn', 'evaluate', 'manage'])
        library = next(e for e in groups[1]['entries'] if e['slug'] == 'library')
        self.assertEqual(library['children'][0]['slug'], 'knowledge')
        self.assertEqual(library['children'][-1]['slug'], 'components')

    def test_participant_has_no_manage_group(self):
        ana = User.objects.get(username='ana')
        self.assertNotIn('manage', [g['key'] for g in menu(ana)])

    def test_topic_page_marks_library_as_parent(self):
        self.login('ana')
        response = self.client.get('/p/mainframe/')
        self.assertContains(response, 'data-nav-toggle="library"')
        self.assertContains(response, 'data-current="true"')


@override_settings(CICC_LOGIN_MAX_FAILURES=3, CICC_LOGIN_LOCK_MINUTES=15)
class SignInLock(MixBase):
    def post(self, password):
        return self.client.post('/login/', {'username': 'ana', 'password': password})

    def test_same_message_for_unknown_user_and_wrong_password(self):
        wrong = self.post('incorrecta')
        unknown = self.client.post('/login/', {'username': 'nadie', 'password': 'x'})
        self.assertContains(wrong, 'Usuario o contraseña incorrectos.')
        self.assertContains(unknown, 'Usuario o contraseña incorrectos.')

    def test_locks_after_failures_even_with_right_password(self):
        self.post('mal-1')
        self.post('mal-2')
        locked = self.post('mal-3')
        self.assertContains(locked, 'Demasiados intentos fallidos')
        self.assertContains(self.post(PASSWORD), 'Demasiados intentos fallidos')
        self.assertNotIn('_auth_user_id', self.client.session)
        self.assertTrue(
            Audit.objects.filter(action__startswith='Inicio de sesión bloqueado').exists()
        )

    def test_lock_expires(self):
        for _ in range(3):
            self.post('mal')
        LoginFailure.objects.update(locked_until=timezone.now() - timedelta(seconds=1))
        response = self.post(PASSWORD)
        self.assertEqual(response.status_code, 302)
        self.assertFalse(LoginFailure.objects.filter(username='ana').exists())

    def test_success_is_audited(self):
        self.assertEqual(self.post(PASSWORD).status_code, 302)
        self.assertTrue(
            Audit.objects.filter(
                user__username='ana', action__startswith='Inicio de sesión correcto'
            )
        )

    def test_inactive_account_gets_the_generic_message(self):
        User.objects.filter(username='ana').update(is_active=False)
        self.assertContains(self.post(PASSWORD), 'Usuario o contraseña incorrectos.')


class PasswordAndLanguage(MixBase):
    def test_change_own_password(self):
        self.login('ana')
        response = self.client.post(
            '/cuenta/contrasena/',
            {
                'old_password': PASSWORD,
                'new_password1': 'OtraClaveSegura!77',
                'new_password2': 'OtraClaveSegura!77',
            },
        )
        self.assertContains(response, 'Tu contraseña se cambió')
        self.assertTrue(User.objects.get(username='ana').check_password('OtraClaveSegura!77'))
        self.assertTrue(Audit.objects.filter(action='Cambio de contraseña propio').exists())

    def test_wrong_current_password_is_rejected(self):
        self.login('ana')
        self.client.post(
            '/cuenta/contrasena/',
            {
                'old_password': 'x',
                'new_password1': 'OtraClave!77xx',
                'new_password2': 'OtraClave!77xx',
            },
        )
        self.assertTrue(User.objects.get(username='ana').check_password(PASSWORD))

    def test_language_switch(self):
        self.login('ana')
        self.client.post('/idioma/', {'language': 'en', 'next': '/p/library/'})
        self.assertContains(self.client.get('/p/library/'), 'Search resources, lessons')
        response = self.client.post('/idioma/', {'language': 'es', 'next': 'https://evil.example/'})
        self.assertEqual(response['Location'], '/')


class Users(MixBase):
    def test_admin_creates_a_user_with_a_role(self):
        self.login('admin')
        role = Group.objects.get(name='Participante')
        response = self.client.post(
            '/usuarios/nuevo/',
            {
                'username': 'nuevo.qa',
                'full_name': 'Nueva Persona',
                'password': 'ClaveSegura!2026x',
                'role': role.pk,
            },
        )
        self.assertEqual(response.status_code, 302)
        user = User.objects.get(username='nuevo.qa')
        self.assertTrue(user.groups.filter(name='Participante').exists())

    def test_weak_password_and_taken_username_are_rejected(self):
        self.login('admin')
        role = Group.objects.first()
        response = self.client.post(
            '/usuarios/nuevo/',
            {'username': 'ANA', 'full_name': 'X', 'password': '123', 'role': role.pk},
        )
        self.assertContains(response, 'Ya existe una cuenta con ese usuario.')
        self.assertFalse(User.objects.filter(username='ANA').exists())

    def test_participant_cannot_manage_users(self):
        self.login('ana')
        self.assertEqual(self.client.get('/usuarios/nuevo/').status_code, 403)
        diego = User.objects.get(username='diego')
        self.assertEqual(
            self.client.post(f'/usuarios/{diego.pk}/estado/', {'active': '0'}).status_code, 403
        )

    def test_deactivate_and_reactivate(self):
        self.login('admin')
        diego = User.objects.get(username='diego')
        LoginFailure.objects.create(username='diego', client_address='1.2.3.4', failures=9)
        self.client.post(f'/usuarios/{diego.pk}/estado/', {'active': '0'})
        self.assertFalse(User.objects.get(pk=diego.pk).is_active)
        self.client.post(f'/usuarios/{diego.pk}/estado/', {'active': '1'})
        self.assertTrue(User.objects.get(pk=diego.pk).is_active)
        self.assertFalse(LoginFailure.objects.filter(username='diego').exists())

    def test_admin_cannot_deactivate_self(self):
        self.login('admin')
        admin = User.objects.get(username='admin')
        response = self.client.post(f'/usuarios/{admin.pk}/estado/', {'active': '0'})
        self.assertEqual(response.status_code, 409)
        self.assertTrue(User.objects.get(pk=admin.pk).is_active)


class SectionEditor(MixBase):
    def form_data(self, **extra):
        data = {
            'title': 'Teoría de videos',
            'intro_html': '<p>Hola</p><script>x()</script>',
            'blocks-TOTAL_FORMS': '2',
            'blocks-INITIAL_FORMS': '0',
            'blocks-MIN_NUM_FORMS': '0',
            'blocks-MAX_NUM_FORMS': '1000',
            'blocks-0-position': '2',
            'blocks-0-title': 'Segundo',
            'blocks-0-body_html': '<p>B</p>',
            'blocks-1-position': '1',
            'blocks-1-title': 'Primero',
            'blocks-1-body_html': '<p>A</p>',
        }
        data.update(extra)
        return data

    def test_editor_saves_sanitized_and_ordered(self):
        self.login('diego')
        response = self.client.post('/p/videos/editar/', self.form_data())
        self.assertEqual(response.status_code, 302)
        page = SectionPage.objects.get(slug='videos')
        self.assertEqual(page.intro_html, '<p>Hola</p>')
        self.assertEqual([b.title for b in page.blocks.all()], ['Primero', 'Segundo'])
        self.assertEqual([b.position for b in page.blocks.all()], [1, 2])
        self.assertEqual(page.updated_by.username, 'diego')

    def test_participant_cannot_edit(self):
        self.login('ana')
        self.assertEqual(self.client.post('/p/videos/editar/', self.form_data()).status_code, 403)


class LibraryTopics(MixBase):
    def test_library_shows_topics_with_progress(self):
        self.login('ana')
        lesson = LearningPath.objects.get(slug='fundamentos-qa').lessons.first()
        Progress.objects.create(user=User.objects.get(username='ana'), lesson=lesson)
        response = self.client.get('/p/library/')
        self.assertContains(response, 'Conocimiento del área')
        topic = next(t for t in response.context['topics'] if t['slug'] == 'lifecycle')
        self.assertEqual(topic['done_count'], 1)
        self.assertGreater(topic['percent'], 0)

    def test_topic_page_lists_its_courses(self):
        self.login('ana')
        self.assertContains(self.client.get('/p/lifecycle/'), 'Fundamentos QA')
        self.assertContains(self.client.get('/p/procedures/'), 'Cursos de este tema')

    def test_editor_assigns_a_topic(self):
        self.login('diego')
        path = LearningPath.objects.get(slug='fundamentos-qa-mainframe')
        self.client.post(f'/rutas/{path.slug}/tema/', {'topic': 'mainframe'})
        self.assertEqual(LearningPath.objects.get(pk=path.pk).topic, 'mainframe')
        self.client.post(f'/rutas/{path.slug}/tema/', {'topic': 'no-existe'})
        self.assertEqual(LearningPath.objects.get(pk=path.pk).topic, 'mainframe')

    def test_lessons_filter(self):
        self.login('ana')
        lesson = Lesson.objects.first()
        Progress.objects.create(user=User.objects.get(username='ana'), lesson=lesson)
        done = self.client.get('/p/lessons/?estado=done').context['lessons']
        pending = self.client.get('/p/lessons/?estado=pending').context['lessons']
        self.assertEqual([item.pk for item in done], [lesson.pk])
        self.assertNotIn(lesson.pk, [item.pk for item in pending])


class Editorial(MixBase):
    def test_move_lesson_keeps_progress(self):
        self.login('diego')
        lesson = LearningPath.objects.get(slug='qa-avanzado').lessons.first()
        Progress.objects.create(user=User.objects.get(username='ana'), lesson=lesson)
        target = LearningPath.objects.get(slug='fundamentos-qa')
        last = target.lessons.order_by('-position').first().position
        self.client.post(f'/lecciones/{lesson.pk}/mover/', {'path': target.pk})
        lesson.refresh_from_db()
        self.assertEqual(lesson.path, target)
        self.assertEqual(lesson.position, last + 1)
        self.assertTrue(Progress.objects.filter(lesson=lesson).exists())

    def test_new_version_numbers_follow(self):
        self.login('diego')
        resource = Resource.objects.filter(learning_path=None).first()
        before = resource.versions.count()
        top = max([v.number for v in resource.versions.all()], default=0)
        upload = SimpleUploadedFile('guia.txt', b'contenido ficticio')
        response = self.client.post(
            f'/recursos/{resource.pk}/versiones/nueva/', {'notes': 'Ajustes', 'file': upload}
        )
        self.assertEqual(response.status_code, 302)
        self.assertEqual(resource.versions.count(), before + 1)
        self.assertEqual(resource.versions.order_by('-number').first().number, top + 1)

    def test_participant_cannot_edit_content(self):
        self.login('ana')
        resource = Resource.objects.first()
        self.assertEqual(self.client.get(f'/recursos/{resource.pk}/editar/').status_code, 403)
        self.assertEqual(self.client.get('/rutas-nueva/').status_code, 403)


class Assessments(MixBase):
    def setUp(self):
        self.assessment = Assessment.objects.annotate().filter(questions__isnull=False).first()
        self.ana = User.objects.get(username='ana')
        self.login('ana')

    def start(self):
        return self.client.post(f'/exam/{self.assessment.pk}/start/')

    def test_snapshot_keeps_the_questions_of_the_attempt(self):
        self.start()
        attempt = Attempt.objects.get(user=self.ana, finished=False)
        question = self.assessment.questions.order_by('pk').first()
        answers = {str(q['id']): q['correct'] for q in attempt.snapshot}
        self.client.post(
            f'/attempt/{attempt.pk}/save/', json.dumps(answers), content_type='application/json'
        )
        # Cambiar el banco después de iniciar no cambia la nota del intento.
        question.correct = (question.correct + 1) % len(question.options)
        question.save()
        self.client.post(f'/attempt/{attempt.pk}/finish/')
        attempt.refresh_from_db()
        self.assertEqual(attempt.score, 100)

    def test_one_open_attempt(self):
        self.start()
        self.start()
        self.assertEqual(Attempt.objects.filter(user=self.ana, finished=False).count(), 1)

    def test_attempt_limit(self):
        self.assessment.max_attempts = 1
        self.assessment.save()
        self.start()
        attempt = Attempt.objects.get(user=self.ana, finished=False)
        self.client.post(f'/attempt/{attempt.pk}/finish/')
        self.assertEqual(self.start().status_code, 403)
        self.assertContains(self.client.get('/p/assessments/'), 'Ya usaste todos tus intentos')

    def test_expired_attempt_closes_when_opened(self):
        self.start()
        attempt = Attempt.objects.get(user=self.ana, finished=False)
        Attempt.objects.filter(pk=attempt.pk).update(deadline=timezone.now() - timedelta(minutes=1))
        response = self.client.get(f'/attempt/{attempt.pk}/')
        self.assertRedirects(response, f'/results/{attempt.pk}/')
        self.assertTrue(Attempt.objects.get(pk=attempt.pk).finished)

    def test_evaluator_creates_assessment_and_question(self):
        self.client.logout()
        self.login('lucia')
        self.client.post(
            '/evaluaciones/nueva/',
            {
                'title': 'Nueva',
                'area': 'Mainframe',
                'minutes': 15,
                'pass_score': 60,
                'max_attempts': 2,
            },
        )
        created = Assessment.objects.get(title='Nueva')
        self.client.post(
            '/preguntas/nueva/',
            {
                'assessment': created.pk,
                'text': '¿Qué es JCL?',
                'options_text': 'Un lenguaje de control\nUna base de datos\n',
                'correct_number': 1,
                'explanation': 'Describe jobs.',
            },
        )
        question = created.questions.get()
        self.assertEqual(question.options, ['Un lenguaje de control', 'Una base de datos'])
        self.assertEqual(question.correct, 0)

    def test_question_needs_two_options(self):
        self.client.logout()
        self.login('lucia')
        response = self.client.post(
            '/preguntas/nueva/',
            {
                'assessment': self.assessment.pk,
                'text': 'Sola',
                'options_text': 'Única',
                'correct_number': 1,
                'explanation': 'x',
            },
        )
        self.assertContains(response, 'Escribe al menos dos opciones.')


class ExcelSafety(TestCase):
    def test_formula_cells_are_neutralized(self):
        self.assertEqual(safe_cell('=HYPERLINK("x")'), '\'=HYPERLINK("x")')
        self.assertEqual(safe_cell('@SUM(1)'), "'@SUM(1)")
        self.assertEqual(safe_cell('Normal'), 'Normal')
        self.assertEqual(safe_cell(85.0), 85.0)

    def test_archive_with_too_many_parts_is_rejected(self):
        data = io.BytesIO()
        with zipfile.ZipFile(data, 'w') as archive:
            for n in range(250):
                archive.writestr(f'part{n}.xml', '<x/>')
        upload = SimpleUploadedFile('preguntas.xlsx', data.getvalue())
        with self.assertRaisesMessage(ValueError, 'demasiadas partes'):
            check_xlsx_archive(upload)


class Restore(MixBase):
    def test_restore_is_refused_when_there_is_progress(self):
        Progress.objects.create(
            user=User.objects.get(username='ana'), lesson=Lesson.objects.first()
        )
        self.login('admin')
        upload = SimpleUploadedFile('r.json', backup_json().encode())
        response = self.client.post('/backup/restaurar/', {'file': upload, 'confirm': 'REEMPLAZAR'})
        self.assertContains(response, 'ya tiene avance o intentos', status_code=400)

    def test_restore_replaces_the_content(self):
        Progress.objects.all().delete()
        Attempt.objects.all().delete()
        snapshot = backup_json()
        Resource.objects.create(title='Solo local', area='Mainframe', description='x')
        self.login('admin')
        upload = SimpleUploadedFile('r.json', snapshot.encode())
        response = self.client.post('/backup/restaurar/', {'file': upload, 'confirm': 'REEMPLAZAR'})
        self.assertContains(response, 'Respaldo restaurado')
        self.assertFalse(Resource.objects.filter(title='Solo local').exists())

    def test_restore_needs_confirmation_and_permission(self):
        self.login('admin')
        upload = SimpleUploadedFile('r.json', b'[]')
        response = self.client.post('/backup/restaurar/', {'file': upload, 'confirm': 'si'})
        self.assertEqual(response.status_code, 400)
        self.client.logout()
        self.login('diego')
        upload = SimpleUploadedFile('r.json', b'[]')
        response = self.client.post('/backup/restaurar/', {'file': upload, 'confirm': 'REEMPLAZAR'})
        self.assertEqual(response.status_code, 403)

    def test_invalid_file(self):
        Progress.objects.all().delete()
        Attempt.objects.all().delete()
        self.login('admin')
        upload = SimpleUploadedFile('r.json', b'no es json')
        response = self.client.post('/backup/restaurar/', {'file': upload, 'confirm': 'REEMPLAZAR'})
        self.assertContains(response, 'no es un respaldo JSON válido', status_code=400)


class ReportsAndAudit(MixBase):
    def test_audit_limit(self):
        Audit.objects.bulk_create(Audit(action=f'Evento {n}') for n in range(300))
        self.login('admin')
        self.assertEqual(len(self.client.get('/p/audit/').context['audits']), 100)
        self.assertEqual(len(self.client.get('/p/audit/?limite=250').context['audits']), 250)
        self.assertEqual(self.client.get('/p/audit/?limite=9999').context['audit_limit'], 100)

    def test_reports_have_css_bars(self):
        self.login('admin')
        response = self.client.get('/p/reports/')
        self.assertContains(response, 'Resultados por evaluación')
        self.assertEqual(len(response.context['area_bars']), 3)


class Highlight(TestCase):
    def test_highlight_escapes_html(self):
        self.assertEqual(
            highlight('<b>JCL</b> y jcl', 'jcl'),
            '&lt;b&gt;<mark>JCL</mark>&lt;/b&gt; y <mark>jcl</mark>',
        )


class Intro(MixBase):
    def test_anonymous_root_shows_the_intro_first(self):
        self.assertRedirects(self.client.get('/'), '/bienvenida/')
        response = self.client.get('/bienvenida/')
        self.assertContains(response, 'Ingresar a CICC')
        self.assertContains(response, 'href="/login/"')
        self.assertNotContains(response, 'googleapis')

    def test_signed_in_user_skips_the_intro(self):
        self.login('ana')
        self.assertEqual(self.client.get('/').status_code, 200)
        self.assertRedirects(self.client.get('/bienvenida/'), '/')

    def test_protected_pages_still_go_to_login(self):
        self.assertRedirects(
            self.client.get('/p/library/'),
            '/login/?next=/p/library/',
            fetch_redirect_response=False,
        )
