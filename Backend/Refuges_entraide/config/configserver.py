"""Lit la configuration du service dans le Config Server, comme les services Spring."""
import json
import time
from urllib.request import urlopen


def lire(url: str, essais: int = 60) -> dict:
    """IntelliJ lance tout en même temps : on attend le Config Server jusqu'à 2 minutes."""
    for _ in range(essais):
        try:
            with urlopen(f'{url}/refuges/default', timeout=3) as reponse:
                return fusionner(json.load(reponse)['propertySources'])
        except OSError:
            time.sleep(2)
    raise SystemExit(f'Config Server injoignable : {url}. Lancez-le avant ce service.')


def fusionner(sources: list) -> dict:
    """La première source (refuges.properties) est prioritaire sur la suivante (application.properties)."""
    return {cle: valeur for source in reversed(sources) for cle, valeur in source['source'].items()}
