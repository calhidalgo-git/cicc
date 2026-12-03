from django.core.management.base import BaseCommand, CommandError

from hub.services.migration_export import MigrationExportError, export_migration


class Command(BaseCommand):
    help = (
        'Exporta la base a una carpeta para importarla en la API Spring Boot (fase 5). '
        'Incluye personas con su contraseña de Django, contenido, avance, intentos, auditoría, '
        'datos protegidos y adjuntos. Contiene datos reales: no la subas al repositorio.'
    )

    def add_arguments(self, parser):
        parser.add_argument('target', help='Carpeta nueva o vacía donde se escribe el paquete.')

    def handle(self, *args, **options):
        try:
            summary = export_migration(options['target'])
        except MigrationExportError as error:
            raise CommandError(str(error)) from error
        for name, count in summary['counts'].items():
            self.stdout.write(f'{name}: {count}')
        for path in summary['missing_files']:
            self.stdout.write(self.style.WARNING(f'Archivo no encontrado: {path}'))
        for note in summary['notes']:
            self.stdout.write(self.style.WARNING(note))
        self.stdout.write(self.style.SUCCESS(f'Paquete escrito en {options["target"]}'))
