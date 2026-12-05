"""Fase 5 de la migración: paquete de datos para la API Spring Boot."""

import json
import tempfile
from datetime import timedelta
from io import StringIO
from pathlib import Path

from django.contrib.auth.models import Group, User
from django.core.management import call_command
from django.core.management.base import CommandError
from django.test import TestCase
from django.utils import timezone

from ..models import Assessment, Attempt, Lesson, Progress, Question
from ..services.migration_export import TABLES
from .demo import seed_demo


class MigrationExportTests(TestCase):
    @classmethod
    def setUpTestData(cls):
        seed_demo(stdout=StringIO())

    def export(self):
        folder = Path(tempfile.mkdtemp())
        call_command('export_migration', str(folder), stdout=StringIO())
        return folder, json.loads((folder / 'bundle.json').read_text(encoding='utf-8'))

    def test_bundle_has_people_tables_and_counts(self):
        user = User.objects.create_user(
            'migrada', password='Migrada2026!', first_name='Ana', last_name='Ruiz'
        )
        user.groups.add(Group.objects.get(name='Editor'))
        Progress.objects.create(user=user, lesson=Lesson.objects.first())
        folder, bundle = self.export()
        self.assertEqual(bundle['format'], 'cicc-migration')
        self.assertEqual(list(bundle['tables']), TABLES)
        person = next(u for u in bundle['users'] if u['username'] == 'migrada')
        self.assertTrue(person['password'].startswith('pbkdf2_sha256$'))
        self.assertEqual(person['roles'], ['ROLE_EDITOR'])
        self.assertEqual(person['full_name'], 'Ana Ruiz')
        self.assertEqual(bundle['counts']['users'], User.objects.count())
        self.assertEqual(bundle['counts']['progress_records'], Progress.objects.count())
        progress = bundle['tables']['progress_records']
        self.assertIn('migrada', [row['username'] for row in progress])
        self.assertNotIn('user_id', progress[0])
        official = [p for p in bundle['tables']['learning_paths'] if p['slug'] == 'fundamentos-qa']
        self.assertTrue(official[0]['official'])

    def test_attempts_carry_a_snapshot_and_only_one_stays_open(self):
        user = User.objects.create_user('intentos', password='Intentos2026!')
        exam = Assessment.objects.create(title='Migración', area='Mainframe')
        Question.objects.create(
            assessment=exam, text='¿Sí?', options=['sí', 'no'], correct=0, explanation='x'
        )
        deadline = timezone.now() + timedelta(minutes=20)
        # CICC_MIX: la base ya no admite dos intentos abiertos (0018); el anterior está cerrado.
        old = Attempt.objects.create(user=user, assessment=exam, deadline=deadline, finished=True)
        new = Attempt.objects.create(
            user=user, assessment=exam, deadline=deadline, answers={'1': 0}
        )
        _, bundle = self.export()
        rows = {row['id']: row for row in bundle['tables']['attempts']}
        self.assertIsNone(rows[old.pk]['open_assessment_id'])
        self.assertEqual(rows[new.pk]['open_assessment_id'], exam.pk)
        snapshot = json.loads(rows[new.pk]['snapshot'])
        self.assertEqual(snapshot[0]['options'], ['sí', 'no'])
        self.assertEqual(json.loads(rows[new.pk]['answers']), {'1': 0})

    def test_refuses_a_folder_with_files(self):
        folder = Path(tempfile.mkdtemp())
        (folder / 'algo.txt').write_text('x', encoding='utf-8')
        with self.assertRaises(CommandError):
            call_command('export_migration', str(folder), stdout=StringIO())
