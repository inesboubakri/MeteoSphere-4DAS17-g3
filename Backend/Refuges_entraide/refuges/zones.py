"""Chaque microservice écrit la zone à sa façon : « TUN » (Prévisions), « TUN-01 » (Signalements), « Tunis » (Air & Santé)."""
import unicodedata

ZONES = {
    'ARI': 'Ariana', 'BEJ': 'Beja', 'BEN': 'Ben Arous', 'BIZ': 'Bizerte', 'DJE': 'Djerba', 'GAB': 'Gabes',
    'GAF': 'Gafsa', 'JEN': 'Jendouba', 'KAI': 'Kairouan', 'KAS': 'Kasserine', 'KEB': 'Kebili', 'KEF': 'Le Kef',
    'MAH': 'Mahdia', 'MAN': 'La Manouba', 'MED': 'Medenine', 'MON': 'Monastir', 'NAB': 'Nabeul', 'SFX': 'Sfax',
    'SID': 'Sidi Bouzid', 'SIL': 'Siliana', 'SOU': 'Sousse', 'TAT': 'Tataouine', 'TOZ': 'Tozeur', 'TUN': 'Tunis',
    'ZAG': 'Zaghouan',
}
CODES = {nom.upper(): code for code, nom in ZONES.items()}


def code_zone(texte) -> str | None:
    """Code commun de la zone (TUN), ou None si elle est inconnue."""
    sans_accent = unicodedata.normalize('NFD', str(texte or '')).encode('ascii', 'ignore').decode().strip().upper()
    code = sans_accent.split('-')[0]
    return code if code in ZONES else CODES.get(sans_accent)
