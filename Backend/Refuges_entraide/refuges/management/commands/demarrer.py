import atexit

import py_eureka_client.eureka_client as eureka
from django.conf import settings
from django.core.management import BaseCommand, call_command
from django.db import connection

from refuges import communication, tracage


class Command(BaseCommand):
    help = 'Prépare la base, puis lance le service avec Eureka et RabbitMQ.'

    def handle(self, *args, **options):
        nouvelle_base = 'refuges_shelter' not in connection.introspection.table_names()
        call_command('migrate', verbosity=0)
        if nouvelle_base:
            call_command('loaddata', 'demo')
        tracage.demarrer()
        communication.demarrer()
        atexit.register(eureka.stop)
        # ponytail: serveur de développement de Django, gunicorn si le service sort du projet
        call_command('runserver', f'{settings.HOST}:{settings.PORT}', use_reloader=False)
