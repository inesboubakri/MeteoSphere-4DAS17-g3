from rest_framework.exceptions import ValidationError
from rest_framework.views import exception_handler


def repondre(exc, context):
    """Même format que les services Spring : un message par champ (400), sinon {"message": ...}."""
    reponse = exception_handler(exc, context)
    if reponse is None:
        return None
    if isinstance(exc, ValidationError) and isinstance(reponse.data, dict):
        erreurs = {champ: ' '.join(map(str, m)) if isinstance(m, list) else str(m) for champ, m in reponse.data.items()}
        general = erreurs.pop('non_field_errors', None)
        reponse.data = {'message': general} if general else erreurs
    elif isinstance(reponse.data, dict) and 'detail' in reponse.data:
        reponse.data = {'message': reponse.data['detail']}
    return reponse
