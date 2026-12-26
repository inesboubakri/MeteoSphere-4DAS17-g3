"""Token Keycloak : la signature est vérifiée avec les clés publiques du realm MeteoSphere."""
from dataclasses import dataclass, field
from functools import lru_cache

import jwt
from django.conf import settings
from drf_spectacular.extensions import OpenApiAuthenticationExtension
from rest_framework.authentication import BaseAuthentication, get_authorization_header
from rest_framework.exceptions import APIException, AuthenticationFailed, PermissionDenied
from rest_framework.permissions import SAFE_METHODS, BasePermission


@dataclass(frozen=True)
class Utilisateur:
    userId: int | None
    roles: frozenset = field(default_factory=frozenset)
    is_authenticated = True

    @property
    def is_admin(self) -> bool:
        return 'admin' in self.roles

    def id_obligatoire(self) -> int:
        if self.userId is None:
            raise PermissionDenied("Ce compte n'a pas de numéro d'utilisateur.")
        return self.userId


class KeycloakIndisponible(APIException):
    status_code = 503
    default_detail = 'Keycloak ne répond pas.'


@lru_cache
def cles() -> jwt.PyJWKClient:
    return jwt.PyJWKClient(settings.KEYCLOAK_JWKS, timeout=5)


class JetonKeycloak(BaseAuthentication):

    def authenticate(self, request):
        entete = get_authorization_header(request).split()
        if len(entete) != 2 or entete[0].lower() != b'bearer':
            return None
        try:
            jeton = entete[1].decode()
            infos = jwt.decode(jeton, cles().get_signing_key_from_jwt(jeton).key, algorithms=['RS256'],
                               issuer=settings.KEYCLOAK_ISSUER, leeway=60,
                               options={'verify_aud': False, 'require': ['exp', 'iss']})
        except jwt.PyJWKClientConnectionError as e:
            raise KeycloakIndisponible() from e
        except (jwt.PyJWTError, UnicodeDecodeError) as e:
            raise AuthenticationFailed('Token invalide ou expiré.') from e
        # userId pour ahmed et amine, compteId pour un compte créé par inscription
        return Utilisateur(infos.get('userId', infos.get('compteId')), frozenset(infos.get('roles', []))), None

    def authenticate_header(self, request):
        return 'Bearer'


class SwaggerBearer(OpenApiAuthenticationExtension):
    target_class = 'refuges.securite.JetonKeycloak'
    name = 'Keycloak'

    def get_security_definition(self, auto_schema):
        return {'type': 'http', 'scheme': 'bearer', 'bearerFormat': 'JWT'}


class Admin(BasePermission):
    def has_permission(self, request, view):
        return bool(request.user and request.user.is_admin)


class LecturePubliqueEcritureAdmin(Admin):
    def has_permission(self, request, view):
        return request.method in SAFE_METHODS or super().has_permission(request, view)
