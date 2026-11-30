from django.core.management.base import BaseCommand

from hub.services.assessments import load_assessments


class Command(BaseCommand):
    help = (
        'Carga las evaluaciones de hub/content/assessments/. Crea las que falten con sus '
        'preguntas. Una evaluación que ya tiene preguntas no se modifica.'
    )

    def handle(self, *args, **options):
        summary = load_assessments()
        self.stdout.write(
            self.style.SUCCESS(
                f'Evaluaciones creadas: {summary["created"]}; '
                f'preguntas creadas: {summary["questions"]}'
            )
        )
        for title in summary['skipped']:
            self.stdout.write(f'«{title}» ya tiene preguntas: no se modificó.')
