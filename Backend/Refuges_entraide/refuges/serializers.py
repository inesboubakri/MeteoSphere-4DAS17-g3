from rest_framework import serializers

from .models import (
    AIDE_EN_COURS, MISSION_EN_COURS, HelpRequest, Mission, Shelter, StatutAide, StatutMission, Supply, Volunteer,
)
from .zones import code_zone


class ZoneSerializer(serializers.ModelSerializer):
    """Enregistre toujours le code commun : « Tunis » et « TUN-01 » deviennent « TUN »."""

    def validate_zoneId(self, zone):
        code = code_zone(zone)
        if not code:
            raise serializers.ValidationError("Zone inconnue : écrire un gouvernorat (Tunis) ou son code (TUN).")
        return code

    def nouveau(self, donnees, champ):
        """Valeur du champ après la requête (celle déjà enregistrée si la requête ne la donne pas)."""
        return donnees.get(champ, getattr(self.instance, champ, None))


class ShelterSerializer(ZoneSerializer):
    class Meta:
        model = Shelter
        fields = ['idShelter', 'nom', 'latitude', 'longitude', 'zoneId', 'capacite', 'placesLibres', 'ouvert']

    def validate(self, donnees):
        if self.nouveau(donnees, 'placesLibres') > self.nouveau(donnees, 'capacite'):
            raise serializers.ValidationError({'placesLibres': 'Pas plus de places libres que la capacité.'})
        return donnees


class SupplySerializer(serializers.ModelSerializer):
    idShelter = serializers.PrimaryKeyRelatedField(source='shelter', queryset=Shelter.objects.all())

    class Meta:
        model = Supply
        fields = ['idSupply', 'idShelter', 'nom', 'categorie', 'quantite', 'unite']


class HelpRequestSerializer(ZoneSerializer):
    idShelter = serializers.PrimaryKeyRelatedField(
        source='shelter', queryset=Shelter.objects.all(), required=False, allow_null=True)

    class Meta:
        model = HelpRequest
        fields = ['idRequest', 'userId', 'idShelter', 'zoneId', 'latitude', 'longitude', 'typeAide', 'urgence',
                  'statut', 'dateCreation']

    def validate(self, donnees):
        admin = self.context['request'].user.is_admin
        demande = self.instance
        if demande is None:  # une nouvelle demande est toujours en attente, sans abri
            donnees.pop('shelter', None)
            donnees.pop('statut', None)
            return donnees
        if not admin:
            donnees.pop('shelter', None)  # seul l'admin affecte un abri
            if demande.statut not in AIDE_EN_COURS:
                raise serializers.ValidationError('Cette demande est terminée : elle ne peut plus changer.')
            if donnees.get('statut', demande.statut) not in (demande.statut, StatutAide.ANNULEE):
                raise serializers.ValidationError({'statut': 'Vous pouvez seulement annuler votre demande.'})
        abri = donnees.get('shelter')
        if abri and abri != demande.shelter:
            if not abri.ouvert or not abri.placesLibres:
                raise serializers.ValidationError({'idShelter': 'Cet abri est fermé ou complet.'})
            if self.nouveau(donnees, 'statut') == StatutAide.EN_ATTENTE:
                donnees['statut'] = StatutAide.AFFECTEE
        return donnees


class VolunteerSerializer(ZoneSerializer):
    class Meta:
        model = Volunteer
        fields = ['idVolunteer', 'userId', 'zoneId', 'competences', 'vehicule', 'disponible', 'valide']

    def validate(self, donnees):
        utilisateur = self.context['request'].user
        if not utilisateur.is_admin:
            donnees.pop('valide', None)
        if self.instance is None and Volunteer.objects.filter(userId=utilisateur.id_obligatoire()).exists():
            raise serializers.ValidationError('Vous êtes déjà inscrit comme volontaire.')
        return donnees


class DemandeResumeSerializer(serializers.ModelSerializer):
    """Ce que le volontaire doit savoir pour aider, sans l'identité du demandeur."""

    class Meta:
        model = HelpRequest
        fields = ['typeAide', 'urgence', 'zoneId', 'latitude', 'longitude']


class MissionSerializer(serializers.ModelSerializer):
    idRequest = serializers.PrimaryKeyRelatedField(source='request', queryset=HelpRequest.objects.all())
    idVolunteer = serializers.PrimaryKeyRelatedField(source='volunteer', queryset=Volunteer.objects.all())
    demande = DemandeResumeSerializer(source='request', read_only=True)

    class Meta:
        model = Mission
        fields = ['idMission', 'idRequest', 'idVolunteer', 'statut', 'dateAffectation', 'dateFin', 'demande']

    def validate(self, donnees):
        mission = self.instance
        if mission is None:
            donnees.pop('statut', None)
            demande, volontaire = donnees['request'], donnees['volunteer']
            if not (volontaire.valide and volontaire.disponible):
                raise serializers.ValidationError({'idVolunteer': "Ce volontaire n'est pas validé ou pas disponible."})
            if demande.statut not in AIDE_EN_COURS:
                raise serializers.ValidationError({'idRequest': 'Cette demande est terminée.'})
            if demande.missions.filter(volunteer=volontaire, statut__in=MISSION_EN_COURS).exists():
                raise serializers.ValidationError('Ce volontaire a déjà cette mission.')
            return donnees
        # Une mission existante ne change que de statut
        utilisateur, avant = self.context['request'].user, mission.statut
        apres = donnees.get('statut', avant)
        permis = {avant}
        if mission.volunteer.userId == utilisateur.userId:
            permis |= {{StatutMission.PROPOSEE: StatutMission.ACCEPTEE,
                        StatutMission.ACCEPTEE: StatutMission.TERMINEE}.get(avant, avant)}
        if utilisateur.is_admin and avant in MISSION_EN_COURS:
            permis.add(StatutMission.ANNULEE)
        if apres not in permis:
            raise serializers.ValidationError({'statut': f'Passage de {avant} à {apres} non permis.'})
        return {'statut': apres}
