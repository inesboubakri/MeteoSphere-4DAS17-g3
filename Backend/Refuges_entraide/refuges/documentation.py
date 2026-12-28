"""Codes d'erreur ajoutés à Swagger, selon les droits de views.py."""


def codes_erreur(result, generator, request, public):
    for chemin, adresse in result['paths'].items():
        ressource = chemin.split('/')[2]
        for methode, operation in adresse.items():
            stocks_abris = ressource in ('shelters', 'supplies')
            ouvert = stocks_abris and methode == 'get'
            admin = (stocks_abris and methode != 'get'
                     or ressource == 'help-requests' and methode == 'delete'
                     or ressource == 'missions' and methode in ('post', 'delete'))
            codes = operation['responses']
            if 'requestBody' in operation:
                codes['400'] = {'description': 'Saisie invalide'}
            if not ouvert:
                codes['401'] = {'description': 'Token absent, invalide ou expiré'}
            if admin:
                codes['403'] = {'description': "Réservé à l'admin"}
            if '{' in chemin:
                codes['404'] = {'description': "Introuvable, ou la ligne d'un autre utilisateur"}
    return result
