"""Règles qui touchent plusieurs tables."""
from django.db.models import F

from .models import MISSION_EN_COURS, HelpRequest, Shelter, StatutAide, StatutMission, maintenant


def abri_occupe(demande: HelpRequest) -> int | None:
    """Une demande affectée à un abri y occupe une place."""
    return demande.shelter_id if demande.statut == StatutAide.AFFECTEE else None


def deplacer(avant: int | None, apres: int | None) -> None:
    """Libère la place de l'ancien abri et en prend une dans le nouveau."""
    if avant == apres:
        return
    Shelter.objects.filter(pk=avant, placesLibres__lt=F('capacite')).update(placesLibres=F('placesLibres') + 1)
    Shelter.objects.filter(pk=apres, placesLibres__gt=0).update(placesLibres=F('placesLibres') - 1)


def fermer_missions(demande: HelpRequest) -> None:
    """Une demande annulée ou résolue ferme ses missions en cours."""
    fin = {StatutAide.ANNULEE: StatutMission.ANNULEE, StatutAide.RESOLUE: StatutMission.TERMINEE}.get(demande.statut)
    if fin:
        demande.missions.filter(statut__in=MISSION_EN_COURS).update(statut=fin, dateFin=maintenant())


def remettre_en_attente(demande: HelpRequest) -> None:
    """Sans abri ni mission, une demande affectée attend de nouveau."""
    if demande.shelter_id is None and not demande.missions.exclude(statut=StatutMission.ANNULEE).exists():
        HelpRequest.objects.filter(pk=demande.pk, statut=StatutAide.AFFECTEE).update(statut=StatutAide.EN_ATTENTE)


def ouvrir_abris(zone: str) -> int:
    """Danger dans la zone : ouvre ses abris fermés et renvoie leur nombre. L'admin les referme ensuite."""
    return Shelter.objects.filter(zoneId=zone, ouvert=False).update(ouvert=True)
