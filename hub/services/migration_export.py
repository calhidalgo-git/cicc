"""Exporta la base Django para la API nueva en Spring Boot (fase 5 de la migración).

Escribe una carpeta con ``bundle.json`` y ``files/``. ``bundle.json`` trae las personas (con su
contraseña tal como la guarda Django, ``pbkdf2_sha256$…``), las mismas 11 tablas del respaldo con
los nombres de columna de la API, los datos protegidos y las imágenes cifradas, y los conteos de
cada tabla para comparar después. ``files/`` trae los adjuntos de las versiones y las imágenes
cifradas, con la misma ruta relativa que en ``private_storage/``.

Lo cifrado se copia tal cual: la API lo lee con la misma ``CICC_DATA_KEY``. La carpeta contiene
datos reales de la organización: no la subas al repositorio y bórrala después de importarla.
Ver ``memoria/migracion/MIGRACION-DE-DATOS.md``.
"""

import json
import mimetypes
import shutil
from pathlib import Path

from django.contrib.auth import get_user_model
from django.utils import timezone

ROLE_BY_GROUP = {
    'Participante': 'ROLE_PARTICIPANT',
    'Editor': 'ROLE_EDITOR',
    'Evaluador': 'ROLE_EVALUATOR',
    'Administrador': 'ROLE_ADMIN',
}

TABLES = [
    'resources',
    'resource_versions',
    'learning_paths',
    'lessons',
    'section_pages',
    'section_blocks',
    'assessments',
    'questions',
    'progress_records',
    'attempts',
    'audit_records',
    'secrets',
    'private_assets',
]


class MigrationExportError(Exception):
    pass


def _iso(value):
    return value.isoformat() if value else None


def _username(user):
    return user.username if user else None


def _users():
    users = []
    for user in get_user_model().objects.prefetch_related('groups').order_by('id'):
        roles = sorted(
            {ROLE_BY_GROUP[g.name] for g in user.groups.all() if g.name in ROLE_BY_GROUP}
        )
        if user.is_superuser:
            roles = sorted(set(roles) | {'ROLE_ADMIN'})
        full_name = f'{user.first_name} {user.last_name}'.strip()
        users.append(
            {
                'username': user.username,
                'password': user.password,
                'full_name': full_name[:150],
                'active': user.is_active,
                'roles': roles or ['ROLE_PARTICIPANT'],
                'created_at': _iso(user.date_joined),
            }
        )
    return users


def _copy(field_file, files_dir, missing):
    """Copia un archivo de private_storage a files/ con la misma ruta; devuelve esa ruta."""
    if not field_file:
        return None
    relative = field_file.name.replace('\\', '/')
    try:
        source = Path(field_file.path)
    except (NotImplementedError, ValueError):
        missing.append(relative)
        return relative
    if not source.is_file():
        missing.append(relative)
        return relative
    target = files_dir / relative
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(source, target)
    return relative


def _snapshot(assessment):
    """Copia de las preguntas actuales, para intentos anteriores a 0018 (que no guardaban copia)."""
    return [
        {
            'id': q.pk,
            'text': q.text,
            'options': list(q.options),
            'correct': q.correct,
            'explanation': q.explanation,
        }
        for q in assessment.questions.order_by('id')
    ]


def _tables(files_dir, now, missing, notes):
    from hub.models import (
        Assessment,
        Attempt,
        Audit,
        LearningPath,
        Lesson,
        PrivateAsset,
        Progress,
        Question,
        Resource,
        ResourceVersion,
        Secret,
        SectionBlock,
        SectionPage,
    )
    from hub.services.courses import official_slugs

    official = official_slugs()
    stamp = _iso(now)
    tables = {name: [] for name in TABLES}
    for r in Resource.objects.order_by('id'):
        tables['resources'].append(
            {
                'id': r.pk,
                'title': r.title,
                'area': r.area,
                'kind': r.kind,
                'description': r.description,
                'url': r.url,
                'published': r.published,
                'learning_path_id': r.learning_path_id,
                'created_at': stamp,
                'updated_at': stamp,
            }
        )
    for v in ResourceVersion.objects.order_by('id'):
        path = _copy(v.file, files_dir, missing)
        name = Path(v.file.name).name if v.file else None
        tables['resource_versions'].append(
            {
                'id': v.pk,
                'resource_id': v.resource_id,
                'number': v.number,
                'notes': v.notes,
                'file_path': path,
                'file_name': name,
                'content_type': (mimetypes.guess_type(name)[0] or 'application/octet-stream')
                if name
                else None,
                'created_at': _iso(v.created),
                'updated_at': _iso(v.created),
            }
        )
    for p in LearningPath.objects.order_by('id'):
        tables['learning_paths'].append(
            {
                'id': p.pk,
                'slug': p.slug,
                'title': p.title,
                'area': p.area,
                'description': p.description,
                'intro_html': p.intro_html,
                'position': p.position,
                'official': p.slug in official,
                'created_at': stamp,
                'updated_at': stamp,
            }
        )
    for lesson in Lesson.objects.order_by('id'):
        tables['lessons'].append(
            {
                'id': lesson.pk,
                'learning_path_id': lesson.path_id,
                'title': lesson.title,
                'body_html': lesson.body_html,
                'body': lesson.body,
                'position': lesson.position,
                'official_key': lesson.official_key or None,
                'created_at': stamp,
                'updated_at': stamp,
            }
        )
    for page in SectionPage.objects.select_related('updated_by').order_by('id'):
        tables['section_pages'].append(
            {
                'id': page.pk,
                'slug': page.slug,
                'title': page.title,
                'intro_html': page.intro_html,
                'intro': page.intro,
                'origin': (page.origin or 'empty').upper(),
                'source_hash': page.source_hash,
                'updated_by_username': _username(page.updated_by),
                'created_at': _iso(page.updated),
                'updated_at': _iso(page.updated),
            }
        )
    for block in SectionBlock.objects.order_by('id'):
        tables['section_blocks'].append(
            {
                'id': block.pk,
                'page_id': block.page_id,
                'title': block.title,
                'body_html': block.body_html,
                'body': block.body,
                'position': block.position,
                'created_at': stamp,
                'updated_at': stamp,
            }
        )
    for a in Assessment.objects.order_by('id'):
        tables['assessments'].append(
            {
                'id': a.pk,
                'title': a.title,
                'area': a.area,
                'minutes': a.minutes,
                'pass_score': a.pass_score,
                'max_attempts': 0,
                'created_at': stamp,
                'updated_at': stamp,
            }
        )
    for q in Question.objects.order_by('id'):
        tables['questions'].append(
            {
                'id': q.pk,
                'assessment_id': q.assessment_id,
                'text': q.text,
                'options': json.dumps(list(q.options), ensure_ascii=False),
                'correct': q.correct,
                'explanation': q.explanation,
                'created_at': stamp,
                'updated_at': stamp,
            }
        )
    for progress in Progress.objects.select_related('user').order_by('id'):
        tables['progress_records'].append(
            {
                'id': progress.pk,
                'username': progress.user.username,
                'lesson_id': progress.lesson_id,
                'created_at': stamp,
                'updated_at': stamp,
            }
        )
    snapshots = {}
    open_seen = set()
    # El más reciente de cada persona y evaluación queda abierto; los anteriores sin cerrar se
    # marcan como no abiertos para cumplir D9, y la API los cierra al vencer.
    for attempt in Attempt.objects.select_related('user', 'assessment').order_by('-id'):
        if attempt.assessment_id not in snapshots:
            snapshots[attempt.assessment_id] = json.dumps(
                _snapshot(attempt.assessment), ensure_ascii=False
            )
        key = (attempt.user_id, attempt.assessment_id)
        open_id = None
        if not attempt.finished:
            if key in open_seen:
                notes.append(
                    f'Intento {attempt.pk}: había otro abierto más reciente; se deja sin abrir.'
                )
            else:
                open_id = attempt.assessment_id
                open_seen.add(key)
        tables['attempts'].append(
            {
                'id': attempt.pk,
                'username': attempt.user.username,
                'assessment_id': attempt.assessment_id,
                'open_assessment_id': open_id,
                'started_at': _iso(attempt.started),
                'deadline': _iso(attempt.deadline),
                'answers': json.dumps(attempt.answers or {}, ensure_ascii=False),
                'finished': attempt.finished,
                'score': attempt.score,
                'snapshot': (
                    json.dumps(attempt.snapshot, ensure_ascii=False)
                    if attempt.snapshot
                    else snapshots[attempt.assessment_id]
                ),
                'created_at': _iso(attempt.started),
                'updated_at': _iso(attempt.updated),
            }
        )
    tables['attempts'].sort(key=lambda row: row['id'])
    for audit in Audit.objects.select_related('user').order_by('id'):
        tables['audit_records'].append(
            {
                'id': audit.pk,
                'username': _username(audit.user),
                'action': audit.action,
                'created_at': _iso(audit.created),
                'updated_at': _iso(audit.created),
            }
        )
    for secret in Secret.objects.order_by('id'):
        tables['secrets'].append(
            {
                'id': secret.pk,
                'fingerprint': secret.fingerprint,
                'ciphertext': bytes(secret.ciphertext).decode('ascii'),
                'context': secret.context,
                'created_at': _iso(secret.created),
                'updated_at': _iso(secret.created),
            }
        )
    for asset in PrivateAsset.objects.order_by('id'):
        tables['private_assets'].append(
            {
                'id': asset.pk,
                'asset_key': asset.key,
                'content_type': asset.content_type,
                'file_path': _copy(asset.file, files_dir, missing),
                'size': asset.size,
                'created_at': _iso(asset.created),
                'updated_at': _iso(asset.created),
            }
        )
    return tables


def export_migration(target):
    """Escribe la carpeta del paquete. Se niega si la carpeta existe y no está vacía."""
    target = Path(target)
    if target.exists() and any(target.iterdir()):
        raise MigrationExportError(f'La carpeta {target} ya tiene archivos: usa una nueva.')
    files_dir = target / 'files'
    files_dir.mkdir(parents=True, exist_ok=True)
    missing = []
    notes = []
    now = timezone.now()
    users = _users()
    tables = _tables(files_dir, now, missing, notes)
    counts = {'users': len(users)} | {name: len(rows) for name, rows in tables.items()}
    bundle = {
        'format': 'cicc-migration',
        'version': 1,
        'exportedAt': _iso(now),
        'counts': counts,
        'users': users,
        'tables': tables,
    }
    (target / 'bundle.json').write_text(json.dumps(bundle, ensure_ascii=False), encoding='utf-8')
    return {'counts': counts, 'missing_files': missing, 'notes': notes}
