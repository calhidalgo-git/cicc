"""Cierra y califica los intentos vencidos.

En la API Java lo hacía una tarea programada cada 5 minutos. Aquí se programa en el servidor
(cron o el Programador de tareas de Windows), por ejemplo cada 5 minutos. Abrir un intento
vencido, guardar respuestas o reanudar la evaluación también lo cierran.
"""

from django.core.management.base import BaseCommand

from hub.views.exams import close_expired_attempts


class Command(BaseCommand):
    help = 'Cierra y califica los intentos de evaluación vencidos.'

    def handle(self, *args, **options):
        closed = close_expired_attempts()
        self.stdout.write(f'Intentos vencidos cerrados: {closed}')
