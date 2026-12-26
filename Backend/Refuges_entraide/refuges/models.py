"""Tables du diagramme de classes « Refuges & Entraide », avec les mêmes noms de champs."""
from datetime import datetime

from django.core.validators import MaxValueValidator, MinValueValidator
from django.db import models


class CategorieStock(models.TextChoices):
    EAU = 'EAU'
    NOURRITURE = 'NOURRITURE'
    COUVERTURE = 'COUVERTURE'
    MEDICAMENT = 'MEDICAMENT'


class TypeAide(models.TextChoices):
    EVACUATION = 'EVACUATION'
    SOINS = 'SOINS'
    NOURRITURE = 'NOURRITURE'
    HEBERGEMENT = 'HEBERGEMENT'


class Urgence(models.TextChoices):
    FAIBLE = 'FAIBLE'
    MOYENNE = 'MOYENNE'
    CRITIQUE = 'CRITIQUE'


class StatutAide(models.TextChoices):
    EN_ATTENTE = 'EN_ATTENTE'
    AFFECTEE = 'AFFECTEE'
    RESOLUE = 'RESOLUE'
    ANNULEE = 'ANNULEE'


class StatutMission(models.TextChoices):
    PROPOSEE = 'PROPOSEE'
    ACCEPTEE = 'ACCEPTEE'
    TERMINEE = 'TERMINEE'
    ANNULEE = 'ANNULEE'


AIDE_EN_COURS = (StatutAide.EN_ATTENTE, StatutAide.AFFECTEE)
MISSION_EN_COURS = (StatutMission.PROPOSEE, StatutMission.ACCEPTEE)


def maintenant():
    return datetime.now().replace(microsecond=0)


class Position(models.Model):
    zoneId = models.CharField(max_length=50, help_text='Code (TUN) ou nom du gouvernorat (Tunis)')
    latitude = models.FloatField(validators=[MinValueValidator(-90), MaxValueValidator(90)])
    longitude = models.FloatField(validators=[MinValueValidator(-180), MaxValueValidator(180)])

    class Meta:
        abstract = True


class Shelter(Position):
    idShelter = models.BigAutoField(primary_key=True)
    nom = models.CharField(max_length=100)
    capacite = models.PositiveIntegerField()
    placesLibres = models.PositiveIntegerField()
    ouvert = models.BooleanField(default=False)

    class Meta:
        ordering = ['nom']


class Supply(models.Model):
    idSupply = models.BigAutoField(primary_key=True)
    shelter = models.ForeignKey(Shelter, models.CASCADE, related_name='supplies')
    nom = models.CharField(max_length=100)
    categorie = models.CharField(max_length=20, choices=CategorieStock)
    quantite = models.PositiveIntegerField()
    unite = models.CharField(max_length=30)

    class Meta:
        ordering = ['nom']


class HelpRequest(Position):
    idRequest = models.BigAutoField(primary_key=True)
    userId = models.BigIntegerField(editable=False)
    shelter = models.ForeignKey(Shelter, models.SET_NULL, null=True, blank=True, related_name='requests')
    typeAide = models.CharField(max_length=20, choices=TypeAide)
    urgence = models.CharField(max_length=20, choices=Urgence)
    statut = models.CharField(max_length=20, choices=StatutAide, default=StatutAide.EN_ATTENTE)
    dateCreation = models.DateTimeField(default=maintenant, editable=False)

    class Meta:
        ordering = ['-dateCreation', '-idRequest']


class Volunteer(models.Model):
    idVolunteer = models.BigAutoField(primary_key=True)
    userId = models.BigIntegerField(unique=True, editable=False)
    zoneId = models.CharField(max_length=50, help_text='Code (TUN) ou nom du gouvernorat (Tunis)')
    competences = models.CharField(max_length=255)
    vehicule = models.BooleanField(default=False)
    disponible = models.BooleanField(default=True)
    valide = models.BooleanField(default=False)

    class Meta:
        ordering = ['idVolunteer']


class Mission(models.Model):
    idMission = models.BigAutoField(primary_key=True)
    request = models.ForeignKey(HelpRequest, models.CASCADE, related_name='missions')
    volunteer = models.ForeignKey(Volunteer, models.CASCADE, related_name='missions')
    statut = models.CharField(max_length=20, choices=StatutMission, default=StatutMission.PROPOSEE)
    dateAffectation = models.DateTimeField(default=maintenant, editable=False)
    dateFin = models.DateTimeField(null=True, editable=False)

    class Meta:
        ordering = ['-dateAffectation', '-idMission']
