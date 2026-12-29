"""Réglages du microservice. Docker remplace les adresses par des variables d'environnement."""
import os
import sys
from pathlib import Path

from .configserver import lire

BASE_DIR = Path(__file__).resolve().parent.parent

# Exigée par Django ; le service n'a ni session ni cookie, les droits viennent du token Keycloak
SECRET_KEY = os.getenv('SECRET_KEY', 'refuges-secret-dev')
DEBUG = False
ALLOWED_HOSTS = ['*']

INSTALLED_APPS = ['rest_framework', 'drf_spectacular', 'refuges']
MIDDLEWARE = ['refuges.tracage.Tracage', 'django.middleware.common.CommonMiddleware']
ROOT_URLCONF = 'config.urls'
APPEND_SLASH = False
TEMPLATES = [{'BACKEND': 'django.template.backends.django.DjangoTemplates', 'APP_DIRS': True}]

DATABASES = {
    'default': {
        'ENGINE': 'django.db.backends.sqlite3',
        'NAME': os.getenv('DB_PATH', BASE_DIR / 'db.sqlite3'),
        # L'API et la lecture de RabbitMQ écrivent en même temps : attendre son tour au lieu d'échouer
        'OPTIONS': {'timeout': 20, 'transaction_mode': 'IMMEDIATE'},
    }
}
DEFAULT_AUTO_FIELD = 'django.db.models.BigAutoField'

# Dates à l'heure locale, sans fuseau, comme les LocalDateTime des services Spring
LANGUAGE_CODE = 'fr'
TIME_ZONE = 'Africa/Tunis'
USE_TZ = False

REST_FRAMEWORK = {
    'DEFAULT_AUTHENTICATION_CLASSES': ['refuges.securite.JetonKeycloak'],
    'DEFAULT_PERMISSION_CLASSES': ['rest_framework.permissions.IsAuthenticated'],
    'DEFAULT_RENDERER_CLASSES': ['rest_framework.renderers.JSONRenderer'],
    'DEFAULT_PARSER_CLASSES': ['rest_framework.parsers.JSONParser'],
    'DEFAULT_SCHEMA_CLASS': 'drf_spectacular.openapi.AutoSchema',
    'EXCEPTION_HANDLER': 'refuges.erreurs.repondre',
    'UNAUTHENTICATED_USER': None,
}
SPECTACULAR_SETTINGS = {
    'TITLE': 'Refuges & Entraide API',
    'DESCRIPTION': "Abris, stocks, demandes d'aide, volontaires et missions",
    'VERSION': '1.0.0',
    'POSTPROCESSING_HOOKS': ['drf_spectacular.hooks.postprocess_schema_enums', 'refuges.documentation.codes_erreur'],
    'SERVE_PERMISSIONS': ['rest_framework.permissions.AllowAny'],
    'ENUM_NAME_OVERRIDES': {
        'StatutAide': 'refuges.models.StatutAide',
        'StatutMission': 'refuges.models.StatutMission',
    },
}

LOGGING = {
    'version': 1,
    'disable_existing_loggers': False,
    'formatters': {'simple': {'format': '%(asctime)s %(levelname)s %(name)s : %(message)s'}},
    'handlers': {'console': {'class': 'logging.StreamHandler', 'formatter': 'simple'}},
    'loggers': {'refuges': {'handlers': ['console'], 'level': 'INFO'}},
}

# ---------- MeteoSphere ----------
# Ordre : variable d'environnement (Docker), puis Config Server. Les tests n'ont besoin d'aucun des deux.
CONFIG = {} if 'test' in sys.argv else lire(os.getenv('CONFIG_SERVER_URL', 'http://localhost:8888'))
HOST = os.getenv('HOST', '127.0.0.1')
PORT = int(os.getenv('PORT', CONFIG.get('server.port', 8081)))
EUREKA_URL = os.getenv('EUREKA_URL', CONFIG.get('eureka.client.service-url.defaultZone', ''))
RABBITMQ_HOST = os.getenv('RABBITMQ_HOST', CONFIG.get('spring.rabbitmq.host', ''))
_JWT = 'spring.security.oauth2.resourceserver.jwt.'
ZIPKIN_URL = os.getenv('ZIPKIN_URL', CONFIG.get('management.tracing.export.zipkin.endpoint', 'http://localhost:9411/api/v2/spans'))
KEYCLOAK_ISSUER = os.getenv('KEYCLOAK_ISSUER', CONFIG.get(_JWT + 'issuer-uri', 'http://localhost:8180/realms/MeteoSphere'))
KEYCLOAK_JWKS = os.getenv('KEYCLOAK_JWKS', CONFIG.get(_JWT + 'jwk-set-uri', ''))
