"""Envoie à Zipkin le passage des requêtes dans ce service, comme le font les services Spring.

L'identifiant de la trace voyage dans l'en-tête standard « traceparent » (HTTP et RabbitMQ) :
c'est lui qui relie les étapes de tous les microservices.
"""
import json
import logging
import queue
import re
import secrets
import threading
import time
from contextlib import contextmanager
from contextvars import ContextVar
from http.client import HTTPException
from urllib.request import Request, urlopen

from django.conf import settings

log = logging.getLogger(__name__)
NOM = 'refuges'
FORMAT = re.compile(r'[0-9a-f]{2}-([0-9a-f]{32})-([0-9a-f]{16})-[0-9a-f]{2}')

# (identifiant de la trace, identifiant de l'étape) en cours
_courant: ContextVar[tuple[str, str] | None] = ContextVar('trace', default=None)
# Limitée : si Zipkin est arrêté, les étapes en trop sont perdues, jamais la requête
_attente: queue.Queue = queue.Queue(maxsize=1000)


def entetes() -> dict:
    """À joindre à un appel ou à un message pour que le service suivant continue la même trace."""
    courant = _courant.get()
    return {'traceparent': f'00-{courant[0]}-{courant[1]}-01'} if courant else {}


@contextmanager
def etape(nom: str, sorte: str, recu=None):
    """Chronomètre une étape. sorte : SERVER, CLIENT, PRODUCER ou CONSUMER. recu : « traceparent » de l'appelant."""
    venu = FORMAT.fullmatch(str(recu or ''))
    parent = venu.groups() if venu else _courant.get()
    trace, numero = parent[0] if parent else secrets.token_hex(16), secrets.token_hex(8)
    jeton, debut, chrono, tags = _courant.set((trace, numero)), time.time(), time.perf_counter(), {}
    try:
        yield tags
    except Exception as e:
        tags['error'] = type(e).__name__
        raise
    finally:
        _courant.reset(jeton)
        span = {'traceId': trace, 'id': numero, 'kind': sorte, 'name': nom, 'timestamp': int(debut * 1e6),
                'duration': max(1, int((time.perf_counter() - chrono) * 1e6)),
                'localEndpoint': {'serviceName': NOM, 'port': settings.PORT}, 'tags': tags}
        if parent:
            span['parentId'] = parent[1]
        try:
            _attente.put_nowait(span)
        except queue.Full:
            pass


class Tracage:
    """Middleware Django : une étape par requête reçue."""

    def __init__(self, suite):
        self.suite = suite

    def __call__(self, requete):
        with etape(f'http {requete.method.lower()} {requete.path}', 'SERVER', requete.headers.get('traceparent')) as tags:
            reponse = self.suite(requete)
            tags['status'] = str(reponse.status_code)
            if reponse.status_code >= 500:
                tags['error'] = str(reponse.status_code)
            return reponse


def envoyer():
    """Tâche de fond : envoie les étapes par paquets."""
    joignable = True
    while True:
        lot = [_attente.get()]
        time.sleep(1)
        while len(lot) < 100 and not _attente.empty():
            lot.append(_attente.get())
        try:
            urlopen(Request(settings.ZIPKIN_URL, json.dumps(lot).encode(), {'Content-Type': 'application/json'}), timeout=3).close()
            joignable = True
        except (OSError, HTTPException) as e:
            if joignable:  # un seul avertissement par panne
                log.warning('Zipkin injoignable, traces ignorées : %s', e)
            joignable = False


def demarrer():
    threading.Thread(target=envoyer, daemon=True, name='zipkin').start()
