import json
import time
from unittest.mock import Mock, patch

import jwt
from cryptography.hazmat.primitives.asymmetric import rsa
from django.conf import settings
from django.test import SimpleTestCase
from rest_framework.test import APIClient, APITestCase

from config.configserver import fusionner

from . import communication, tracage
from .models import HelpRequest, Mission, Shelter, Volunteer
from .securite import Utilisateur
from .zones import code_zone

ADMIN = Utilisateur(1, frozenset({'admin', 'user'}))
AMINE = Utilisateur(2, frozenset({'user'}))
SARRA = Utilisateur(3, frozenset({'user'}))
DEMANDE = {'zoneId': 'Tunis', 'latitude': 36.8, 'longitude': 10.1, 'typeAide': 'EVACUATION', 'urgence': 'FAIBLE'}


def client(utilisateur=None):
    c = APIClient()
    if utilisateur:
        c.force_authenticate(utilisateur)
    return c


class ZonesTest(SimpleTestCase):
    def test_meme_code_pour_tous_les_services(self):
        for texte in ('TUN', 'tun', 'TUN-01', 'Tunis', ' tunis '):
            self.assertEqual(code_zone(texte), 'TUN')
        self.assertEqual(code_zone('Gabès'), 'GAB')
        self.assertEqual(code_zone('Le Kef'), 'KEF')
        self.assertIsNone(code_zone('Paris'))
        self.assertIsNone(code_zone(None))


class TracageTest(SimpleTestCase):
    def test_continue_la_trace_recue_et_la_transmet(self):
        with patch.object(tracage, '_attente') as attente:
            with tracage.etape('serveur', 'SERVER', f"00-{'a' * 32}-{'b' * 16}-01"):
                with tracage.etape('appel', 'CLIENT'):
                    transmis = tracage.entetes()['traceparent']
        appel, serveur = (a.args[0] for a in attente.put_nowait.call_args_list)
        self.assertEqual((serveur['traceId'], serveur['parentId']), ('a' * 32, 'b' * 16))
        self.assertEqual((appel['traceId'], appel['parentId']), ('a' * 32, serveur['id']))
        self.assertEqual(transmis, f"00-{'a' * 32}-{appel['id']}-01")
        self.assertEqual(tracage.entetes(), {})


class ApiTest(APITestCase):
    def setUp(self):
        self.abri = Shelter.objects.create(nom='Gymnase', zoneId='TUN', latitude=36.8, longitude=10.1,
                                           capacite=10, placesLibres=5, ouvert=True)
        self.danger = patch.object(communication, 'niveau_danger', return_value=None).start()
        self.publier = patch.object(communication, 'publier_demande').start()
        self.addCleanup(patch.stopall)

    def demander(self, utilisateur=AMINE):
        reponse = client(utilisateur).post('/api/help-requests', DEMANDE, format='json')
        self.assertEqual(reponse.status_code, 201, reponse.data)
        return HelpRequest.objects.get(pk=reponse.data['idRequest'])

    def volontaire(self, utilisateur=SARRA, valide=True):
        return Volunteer.objects.create(userId=utilisateur.userId, zoneId='TUN', competences='Soins', valide=valide)

    def places(self):
        self.abri.refresh_from_db()
        return self.abri.placesLibres

    # ----- Droits -----

    def test_abris_publics_en_lecture_seulement(self):
        self.assertEqual(client().get('/api/shelters').status_code, 200)
        self.assertEqual(client().post('/api/shelters', {}, format='json').status_code, 401)
        self.assertEqual(client(AMINE).delete(f'/api/shelters/{self.abri.pk}').status_code, 403)
        self.assertEqual(client().get('/api/help-requests').status_code, 401)

    def test_chacun_ne_voit_que_ses_demandes(self):
        demande = self.demander(AMINE)
        self.assertEqual(client(SARRA).get('/api/help-requests').data, [])
        self.assertEqual(client(SARRA).get(f'/api/help-requests/{demande.pk}').status_code, 404)
        self.assertEqual(len(client(ADMIN).get('/api/help-requests').data), 1)
        self.assertEqual(client(AMINE).delete(f'/api/help-requests/{demande.pk}').status_code, 403)

    # ----- Abris -----

    def test_places_libres_et_zone_controlees(self):
        abri = {'nom': 'A', 'latitude': 36, 'longitude': 10, 'zoneId': 'Sfax', 'capacite': 5, 'placesLibres': 6}
        reponse = client(ADMIN).post('/api/shelters', abri, format='json')
        self.assertEqual((reponse.status_code, list(reponse.data)), (400, ['placesLibres']))
        abri['placesLibres'] = 5
        self.assertEqual(client(ADMIN).post('/api/shelters', abri, format='json').data['zoneId'], 'SFX')
        abri['zoneId'] = 'Paris'
        self.assertIn('zoneId', client(ADMIN).post('/api/shelters', abri, format='json').data)

    # ----- Demandes d'aide -----

    def test_nouvelle_demande_en_attente_et_publiee(self):
        reponse = client(AMINE).post('/api/help-requests', {
            **DEMANDE, 'userId': 99, 'statut': 'RESOLUE', 'idShelter': self.abri.pk}, format='json')
        self.assertEqual((reponse.data['userId'], reponse.data['statut'], reponse.data['idShelter'],
                          reponse.data['zoneId'], reponse.data['urgence']), (2, 'EN_ATTENTE', None, 'TUN', 'FAIBLE'))
        self.publier.assert_called_once()

    def test_vigilance_rouge_rend_la_demande_critique(self):
        self.danger.return_value = 'ROUGE'
        self.assertEqual(self.demander().urgence, 'CRITIQUE')
        self.danger.assert_called_once_with('TUN')

    def test_affecter_un_abri_prend_une_place_et_cloturer_la_rend(self):
        url = f'/api/help-requests/{self.demander().pk}'
        reponse = client(ADMIN).patch(url, {'idShelter': self.abri.pk}, format='json')
        self.assertEqual((reponse.data['statut'], self.places()), ('AFFECTEE', 4))
        client(ADMIN).patch(url, {'statut': 'RESOLUE'}, format='json')
        self.assertEqual(self.places(), 5)

    def test_abri_ferme_refuse(self):
        Shelter.objects.update(ouvert=False)
        reponse = client(ADMIN).patch(f'/api/help-requests/{self.demander().pk}', {'idShelter': self.abri.pk}, format='json')
        self.assertEqual((reponse.status_code, list(reponse.data)), (400, ['idShelter']))

    def test_utilisateur_annule_mais_ne_cloture_pas(self):
        url = f'/api/help-requests/{self.demander().pk}'
        client(ADMIN).patch(url, {'idShelter': self.abri.pk}, format='json')
        self.assertEqual(client(AMINE).patch(url, {'statut': 'RESOLUE'}, format='json').status_code, 400)
        self.assertEqual(client(AMINE).patch(url, {'statut': 'ANNULEE'}, format='json').status_code, 200)
        self.assertEqual(self.places(), 5)
        self.assertEqual(client(AMINE).patch(url, {'urgence': 'MOYENNE'}, format='json').status_code, 400)

    # ----- Volontaires et missions -----

    def test_inscription_unique_et_validee_par_admin(self):
        profil = {'zoneId': 'TUN', 'competences': 'Soins', 'valide': True}
        reponse = client(SARRA).post('/api/volunteers', profil, format='json')
        self.assertEqual((reponse.status_code, reponse.data['valide']), (201, False))
        self.assertEqual(client(SARRA).post('/api/volunteers', profil, format='json').status_code, 400)
        url = f'/api/volunteers/{reponse.data["idVolunteer"]}'
        self.assertFalse(client(SARRA).patch(url, {'valide': True}, format='json').data['valide'])
        self.assertTrue(client(ADMIN).patch(url, {'valide': True}, format='json').data['valide'])

    def test_mission_du_debut_a_la_fin(self):
        demande, volontaire = self.demander(), self.volontaire()
        mission = {'idRequest': demande.pk, 'idVolunteer': volontaire.pk}
        self.assertEqual(client(SARRA).post('/api/missions', mission, format='json').status_code, 403)
        cree = client(ADMIN).post('/api/missions', mission, format='json').data
        demande.refresh_from_db()
        self.assertEqual((cree['statut'], demande.statut), ('PROPOSEE', 'AFFECTEE'))
        self.assertEqual(client(ADMIN).post('/api/missions', mission, format='json').status_code, 400)

        url = f'/api/missions/{cree["idMission"]}'
        self.assertEqual(client(AMINE).get(url).status_code, 404)
        self.assertEqual(client(SARRA).get(url).data['demande']['typeAide'], 'EVACUATION')
        self.assertEqual(client(SARRA).patch(url, {'statut': 'TERMINEE'}, format='json').status_code, 400)
        self.assertEqual(client(SARRA).patch(url, {'statut': 'ACCEPTEE'}, format='json').status_code, 200)
        self.assertIsNotNone(client(SARRA).patch(url, {'statut': 'TERMINEE'}, format='json').data['dateFin'])

    def test_volontaire_non_valide_refuse(self):
        mission = {'idRequest': self.demander().pk, 'idVolunteer': self.volontaire(valide=False).pk}
        reponse = client(ADMIN).post('/api/missions', mission, format='json')
        self.assertEqual((reponse.status_code, list(reponse.data)), (400, ['idVolunteer']))

    def test_sans_volontaire_la_demande_attend_de_nouveau(self):
        demande, volontaire = self.demander(), self.volontaire()
        mission = {'idRequest': demande.pk, 'idVolunteer': volontaire.pk}
        cree = client(ADMIN).post('/api/missions', mission, format='json').data
        client(ADMIN).patch(f'/api/missions/{cree["idMission"]}', {'statut': 'ANNULEE'}, format='json')
        demande.refresh_from_db()
        self.assertEqual(demande.statut, 'EN_ATTENTE')
        client(ADMIN).post('/api/missions', mission, format='json')
        self.assertEqual(client(SARRA).delete(f'/api/volunteers/{volontaire.pk}').status_code, 204)
        demande.refresh_from_db()
        self.assertEqual((demande.statut, Mission.objects.count()), ('EN_ATTENTE', 0))

    # ----- Messages reçus -----

    def test_air_dangereux_ou_vigilance_rouge_ouvre_les_abris_de_la_zone(self):
        # Formats réels : Air & Santé envoie un numéro et un nom, Signalements un code
        air = {'zoneId': 23, 'zone': 'Tunis', 'ancienNiveau': 'BON', 'nouveauNiveau': 'DANGEREUX'}
        vigilance = {'zoneId': 'TUN-01', 'previousLevel': 'VERT', 'newLevel': 'ROUGE'}
        for evenement, message, ouvert in (
                (communication.AIR, air, True), (communication.AIR, {**air, 'nouveauNiveau': 'MAUVAIS'}, False),
                (communication.AIR, {**air, 'zone': 'Sfax'}, False),
                (communication.VIGILANCE, vigilance, True),
                (communication.VIGILANCE, {'zoneId': 'TUN-01', 'nouveauNiveau': 'ROUGE'}, True),
                (communication.VIGILANCE, {**vigilance, 'newLevel': 'ORANGE'}, False)):
            with self.subTest(message):
                Shelter.objects.update(ouvert=False)
                communication.traiter(evenement, json.dumps(message).encode())
                self.abri.refresh_from_db()
                self.assertEqual(self.abri.ouvert, ouvert)

    def test_message_illisible_ignore(self):
        for corps in (b'pas du json', b'[]', b'{}', b'{"zone": "Tunis", "nouveauNiveau": 3}'):
            communication.traiter(communication.AIR, corps)


class SynchroneTest(SimpleTestCase):
    def test_niveau_le_plus_haut_de_la_zone(self):
        page = {'content': [{'zone': 'TUN-01', 'niveau': 'JAUNE'}, {'zone': 'TUN-01', 'niveau': 'ROUGE'},
                            {'zone': 'GAB-01', 'niveau': 'ORANGE'}]}
        with patch.object(communication.eureka, 'do_service', return_value=page):
            self.assertEqual(communication.niveau_danger('TUN'), 'ROUGE')
            self.assertIsNone(communication.niveau_danger('SFX'))

    def test_signalements_arrete(self):
        with patch.object(communication.eureka, 'do_service', side_effect=OSError('arrêté')):
            self.assertIsNone(communication.niveau_danger('TUN'))


class JetonTest(APITestCase):
    def setUp(self):
        self.cle = rsa.generate_private_key(public_exponent=65537, key_size=2048)
        cles = Mock(get_signing_key_from_jwt=Mock(return_value=Mock(key=self.cle.public_key())))
        patch('refuges.securite.cles', return_value=cles).start()
        self.addCleanup(patch.stopall)

    def appeler(self, cle=None, **infos):
        jeton = jwt.encode({'iss': settings.KEYCLOAK_ISSUER, 'exp': time.time() + 300, 'roles': ['user'], 'userId': 2, **infos},
                           cle or self.cle, algorithm='RS256')
        return APIClient().get('/api/volunteers', headers={'Authorization': f'Bearer {jeton}'}).status_code

    def test_seul_un_token_du_realm_est_accepte(self):
        self.assertEqual(self.appeler(), 200)
        self.assertEqual(self.appeler(exp=time.time() - 300), 401)
        self.assertEqual(self.appeler(iss='http://autre'), 401)
        self.assertEqual(self.appeler(cle=rsa.generate_private_key(public_exponent=65537, key_size=2048)), 401)
        self.assertEqual(self.appeler(userId=None), 403)


class ConfigServerTest(SimpleTestCase):
    def test_le_fichier_du_service_passe_avant_la_configuration_commune(self):
        sources = [{'source': {'server.port': 8081}}, {'source': {'server.port': 1, 'spring.rabbitmq.host': 'localhost'}}]
        self.assertEqual(fusionner(sources), {'server.port': 8081, 'spring.rabbitmq.host': 'localhost'})
