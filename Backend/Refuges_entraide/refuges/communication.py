"""Échanges avec les autres microservices : Eureka, appel synchrone et messages RabbitMQ."""
import json
import logging
import threading
import time
from urllib.request import urlopen

import pika
import py_eureka_client.eureka_client as eureka
from django.conf import settings
from django.db import close_old_connections

from . import services, tracage
from .zones import code_zone

log = logging.getLogger(__name__)

EXCHANGE = 'meteosphere.events'
HELP_REQUESTED = 'help.requested'
VIGILANCE = 'vigilance.level.changed'
AIR = 'air.quality.changed'
# Une queue par événement, propre à Refuges : les autres services reçoivent leur propre copie
QUEUES = {VIGILANCE: 'refuges.vigilance.queue', AIR: 'refuges.air.queue'}
NIVEAUX = ['VERT', 'JAUNE', 'ORANGE', 'ROUGE']


# ---------- Eureka ----------

def inscrire_eureka():
    """Attend qu'Eureka réponde (IntelliJ démarre tout en même temps), puis s'inscrit sous le nom REFUGES."""
    while True:
        try:
            urlopen(settings.EUREKA_URL.rstrip('/') + '/apps', timeout=3).close()
            break
        except OSError:
            time.sleep(3)
    # Sur le PC, le service écoute seulement en local ; dans Docker, Eureka reçoit l'adresse du conteneur
    adresse = {'instance_host': settings.HOST, 'instance_ip': settings.HOST} if settings.HOST != '0.0.0.0' else {}
    eureka.init(eureka_server=settings.EUREKA_URL, app_name='REFUGES', instance_port=settings.PORT,
                renewal_interval_in_secs=10, duration_in_secs=30, **adresse)
    log.info('Inscrit dans Eureka : REFUGES')


# ---------- Synchrone : Signalements & Vigilance ----------

def niveau_danger(zone: str) -> str | None:
    """Niveau de vigilance le plus haut de la zone, ou None : l'aide ne doit jamais attendre un service arrêté."""
    try:
        with tracage.etape('http get /api/vigilance/zones', 'CLIENT'):
            page = eureka.do_service('SIGNALEMENTS-VIGILANCE', '/api/vigilance/zones?size=100', return_type='json',
                                     prefer_ip=True, timeout=3, headers=tracage.entetes())
        niveaux = [v['niveau'] for v in page['content'] if code_zone(v['zone']) == zone and v['niveau'] in NIVEAUX]
        return max(niveaux, key=NIVEAUX.index, default=None)
    except Exception as e:  # la bibliothèque lève des erreurs de plusieurs types
        log.warning('Signalements injoignable, niveau de danger ignoré : %s', e)
        return None


# ---------- Asynchrone : RabbitMQ ----------

def _connexion():
    connexion = pika.BlockingConnection(pika.ConnectionParameters(
        settings.RABBITMQ_HOST, socket_timeout=3, blocked_connection_timeout=5))
    canal = connexion.channel()
    canal.exchange_declare(EXCHANGE, 'topic', durable=True)
    return connexion, canal


def publier_demande(demande):
    """Publie help.requested. RabbitMQ arrêté ne doit pas empêcher d'enregistrer la demande."""
    message = json.dumps({
        'idRequest': demande.idRequest, 'userId': demande.userId, 'zoneId': demande.zoneId,
        'latitude': demande.latitude, 'longitude': demande.longitude, 'typeAide': demande.typeAide,
        'urgence': demande.urgence, 'dateCreation': demande.dateCreation.isoformat(),
    }, ensure_ascii=False)
    try:
        # ponytail: une connexion par message, une connexion partagée si les demandes deviennent très nombreuses
        connexion, canal = _connexion()
        # text/plain : les services Spring lisent les messages en String
        with tracage.etape(f'{HELP_REQUESTED} send', 'PRODUCER'):
            canal.basic_publish(EXCHANGE, HELP_REQUESTED, message.encode(), pika.BasicProperties(
                content_type='text/plain', content_encoding='UTF-8', delivery_mode=pika.DeliveryMode.Persistent,
                headers=tracage.entetes()))
        connexion.close()
        log.info('%s envoyé : %s', HELP_REQUESTED, message)
    except (pika.exceptions.AMQPError, OSError) as e:
        log.warning('RabbitMQ indisponible, %s non envoyé : %r', HELP_REQUESTED, e)


def traiter(evenement: str, corps: bytes):
    """Vigilance rouge ou air dangereux : ouvre les abris de la zone."""
    try:
        message = json.loads(corps)
        zone = code_zone(message['zoneId'] if evenement == VIGILANCE else message['zone'])
        # Signalements écrit nouveauNiveau, le contrat du projet dit newLevel
        niveau = message['newLevel'] if 'newLevel' in message else message['nouveauNiveau']
        danger = niveau.upper() == ('ROUGE' if evenement == VIGILANCE else 'DANGEREUX')
    except (ValueError, KeyError, TypeError, AttributeError) as e:
        log.warning('%s ignoré, message illisible : %r', evenement, e)
        return
    log.info('%s reçu : zone %s, danger : %s', evenement, zone, 'oui' if danger else 'non')
    if danger and zone:
        log.info('%s abri(s) ouvert(s) dans la zone %s', services.ouvrir_abris(zone), zone)


def ecouter_rabbitmq():
    """Lit les messages en continu et se reconnecte si RabbitMQ redémarre."""
    def recevoir(canal, livraison, proprietes, corps):
        close_old_connections()
        with tracage.etape(f'{livraison.routing_key} receive', 'CONSUMER', (proprietes.headers or {}).get('traceparent')):
            traiter(livraison.routing_key, corps)
        canal.basic_ack(livraison.delivery_tag)  # sans accusé (base en panne), RabbitMQ garde le message

    while True:
        try:
            _, canal = _connexion()
            for evenement, queue in QUEUES.items():
                canal.queue_declare(queue, durable=True)
                canal.queue_bind(queue, EXCHANGE, evenement)
                canal.basic_consume(queue, recevoir)
            log.info('En écoute sur RabbitMQ : %s', ', '.join(QUEUES.values()))
            canal.start_consuming()
        except Exception as e:  # la lecture ne doit jamais s'arrêter
            log.warning('Lecture RabbitMQ interrompue, nouvel essai dans 5 secondes : %r', e)
            time.sleep(5)


def demarrer():
    for tache in (inscrire_eureka, ecouter_rabbitmq):
        threading.Thread(target=tache, daemon=True, name=tache.__name__).start()
