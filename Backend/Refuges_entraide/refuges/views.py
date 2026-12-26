from django.db import transaction
from rest_framework.permissions import IsAuthenticated
from rest_framework.viewsets import ModelViewSet

from . import communication, services
from .models import HelpRequest, Mission, Shelter, StatutAide, StatutMission, Supply, Urgence, Volunteer, maintenant
from .securite import Admin, LecturePubliqueEcritureAdmin
from .serializers import (
    HelpRequestSerializer, MissionSerializer, ShelterSerializer, SupplySerializer, VolunteerSerializer,
)


class ShelterViewSet(ModelViewSet):
    """Abris : lecture publique (Voyages les lit sans token), modification par l'admin."""
    queryset = Shelter.objects.all()
    serializer_class = ShelterSerializer
    permission_classes = [LecturePubliqueEcritureAdmin]


class SupplyViewSet(ModelViewSet):
    """Stocks des abris : lecture publique, modification par l'admin."""
    queryset = Supply.objects.all()
    serializer_class = SupplySerializer
    permission_classes = [LecturePubliqueEcritureAdmin]


class PersonnelViewSet(ModelViewSet):
    """Chacun ne voit que ses lignes ; l'admin les voit toutes. La ligne d'un autre répond 404."""
    proprietaire = 'userId'
    actions_admin = ()

    def get_permissions(self):
        return [Admin() if self.action in self.actions_admin else IsAuthenticated()]

    def get_queryset(self):
        utilisateur = self.request.user
        if utilisateur is None:  # génération de la documentation
            return self.queryset.none()
        lignes = super().get_queryset()
        return lignes if utilisateur.is_admin else lignes.filter(**{self.proprietaire: utilisateur.id_obligatoire()})


class HelpRequestViewSet(PersonnelViewSet):
    """Demandes d'aide : chacun gère les siennes ; l'admin affecte un abri, clôture ou supprime."""
    queryset = HelpRequest.objects.all()
    serializer_class = HelpRequestSerializer
    actions_admin = ('destroy',)

    def perform_create(self, serializer):
        user_id = self.request.user.id_obligatoire()
        # Synchrone : zone en vigilance rouge, la demande devient critique
        if communication.niveau_danger(serializer.validated_data['zoneId']) == 'ROUGE':
            serializer.validated_data['urgence'] = Urgence.CRITIQUE
        demande = serializer.save(userId=user_id)
        # Asynchrone : prévenir Signalements & Vigilance
        communication.publier_demande(demande)

    @transaction.atomic
    def perform_update(self, serializer):
        abri_avant = services.abri_occupe(serializer.instance)
        demande = serializer.save()
        services.deplacer(abri_avant, services.abri_occupe(demande))
        services.fermer_missions(demande)

    @transaction.atomic
    def perform_destroy(self, demande):
        services.deplacer(services.abri_occupe(demande), None)
        demande.delete()


class VolunteerViewSet(PersonnelViewSet):
    """Volontaires : chacun s'inscrit, modifie ou se retire ; l'admin valide."""
    queryset = Volunteer.objects.all()
    serializer_class = VolunteerSerializer

    def perform_create(self, serializer):
        serializer.save(userId=self.request.user.id_obligatoire())

    @transaction.atomic
    def perform_destroy(self, volontaire):
        demandes = list(HelpRequest.objects.filter(missions__volunteer=volontaire).distinct())
        volontaire.delete()
        for demande in demandes:
            services.remettre_en_attente(demande)


class MissionViewSet(PersonnelViewSet):
    """Missions : l'admin les crée et les annule ; le volontaire accepte puis termine les siennes."""
    queryset = Mission.objects.select_related('request', 'volunteer')
    serializer_class = MissionSerializer
    proprietaire = 'volunteer__userId'
    actions_admin = ('create', 'destroy')

    @transaction.atomic
    def perform_create(self, serializer):
        mission = serializer.save()
        HelpRequest.objects.filter(pk=mission.request_id).update(statut=StatutAide.AFFECTEE)

    @transaction.atomic
    def perform_update(self, serializer):
        fin = {'dateFin': maintenant()} if (
            serializer.validated_data['statut'] == StatutMission.TERMINEE and not serializer.instance.dateFin) else {}
        services.remettre_en_attente(serializer.save(**fin).request)

    @transaction.atomic
    def perform_destroy(self, mission):
        demande = mission.request
        mission.delete()
        services.remettre_en_attente(demande)
