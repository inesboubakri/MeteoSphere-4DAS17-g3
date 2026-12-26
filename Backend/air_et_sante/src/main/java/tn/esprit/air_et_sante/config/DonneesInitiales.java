package tn.esprit.air_et_sante.config;

import tn.esprit.air_et_sante.domain.enums.SituationSante;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.HealthAdvice;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.OrigineZone;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.domain.enums.TypeZone;
import tn.esprit.air_et_sante.repository.IAirReadingRepository;
import tn.esprit.air_et_sante.repository.IAirZoneRepository;
import tn.esprit.air_et_sante.repository.IHealthAdviceRepository;
import tn.esprit.air_et_sante.repository.IPollutantRepository;
import tn.esprit.air_et_sante.repository.ITachePlanifieeRepository;
import tn.esprit.air_et_sante.domain.TachePlanifiee;
import tn.esprit.air_et_sante.domain.enums.NomTache;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Les 24 gouvernorats, les 6 polluants d'Open-Meteo et les conseils, créés une seule fois. */
@Component
@RequiredArgsConstructor
@Slf4j
public class DonneesInitiales {

    private static final long VERROU = 8087L;

    private record Gouvernorat(String nom, double latitude, double longitude, TypeZone type) {
    }

    private record PolluantStandard(String symbole, String nom, double seuil, String effets) {
    }

    private static final List<Gouvernorat> GOUVERNORATS = List.of(
            new Gouvernorat("Ariana", 36.8665, 10.1647, TypeZone.RESIDENTIEL),
            new Gouvernorat("Béja", 36.7256, 9.1817, TypeZone.RESIDENTIEL),
            new Gouvernorat("Ben Arous", 36.7531, 10.2189, TypeZone.RESIDENTIEL),
            new Gouvernorat("Bizerte", 37.2744, 9.8739, TypeZone.COTIER),
            new Gouvernorat("Gabès", 33.8815, 10.0982, TypeZone.COTIER),
            new Gouvernorat("Gafsa", 34.4250, 8.7842, TypeZone.RESIDENTIEL),
            new Gouvernorat("Jendouba", 36.5011, 8.7803, TypeZone.RESIDENTIEL),
            new Gouvernorat("Kairouan", 35.6781, 10.0963, TypeZone.RESIDENTIEL),
            new Gouvernorat("Kasserine", 35.1676, 8.8365, TypeZone.RESIDENTIEL),
            new Gouvernorat("Kébili", 33.7044, 8.9690, TypeZone.RESIDENTIEL),
            new Gouvernorat("Le Kef", 36.1742, 8.7049, TypeZone.RESIDENTIEL),
            new Gouvernorat("Mahdia", 35.5047, 11.0622, TypeZone.COTIER),
            new Gouvernorat("La Manouba", 36.8081, 10.0972, TypeZone.RESIDENTIEL),
            new Gouvernorat("Médenine", 33.3549, 10.5055, TypeZone.RESIDENTIEL),
            new Gouvernorat("Monastir", 35.7643, 10.8113, TypeZone.COTIER),
            new Gouvernorat("Nabeul", 36.4561, 10.7376, TypeZone.COTIER),
            new Gouvernorat("Sfax", 34.7406, 10.7603, TypeZone.COTIER),
            new Gouvernorat("Sidi Bouzid", 35.0382, 9.4858, TypeZone.RESIDENTIEL),
            new Gouvernorat("Siliana", 36.0850, 9.3708, TypeZone.RESIDENTIEL),
            new Gouvernorat("Sousse", 35.8256, 10.6370, TypeZone.COTIER),
            new Gouvernorat("Tataouine", 32.9297, 10.4518, TypeZone.RESIDENTIEL),
            new Gouvernorat("Tozeur", 33.9197, 8.1335, TypeZone.RESIDENTIEL),
            new Gouvernorat("Tunis", 36.8065, 10.1815, TypeZone.RESIDENTIEL),
            new Gouvernorat("Zaghouan", 36.4029, 10.1429, TypeZone.RESIDENTIEL));

    // Seuils de départ en µg/m3 : l'administrateur peut les modifier
    private static final List<PolluantStandard> POLLUANTS = List.of(
            new PolluantStandard("PM2.5", "Particules fines", 50, "Pénètrent dans les poumons, aggravent l'asthme"),
            new PolluantStandard("PM10", "Particules en suspension", 80, "Irritent le nez, la gorge et les bronches"),
            new PolluantStandard("NO2", "Dioxyde d'azote", 200, "Irrite les bronches, favorise les crises d'asthme"),
            new PolluantStandard("SO2", "Dioxyde de soufre", 500, "Irritation des voies respiratoires"),
            new PolluantStandard("O3", "Ozone", 240, "Toux, essoufflement"),
            new PolluantStandard("CO", "Monoxyde de carbone", 10_000, "Réduit l'oxygène transporté par le sang"));

    private record Conseil(ProfilSante profil, IndiceQualiteAir niveau, String message) {
    }

    private static final String SOURCE_CONSEILS =
            "D'après l'Agence européenne pour l'environnement et le ministère français de la Santé";

    // Un conseil par profil et par niveau : l'administrateur peut les modifier
    private static final List<Conseil> CONSEILS = List.of(
            new Conseil(ProfilSante.ADULTE_SAIN, IndiceQualiteAir.BON,
                    "Bon air : profitez de vos activités habituelles dehors."),
            new Conseil(ProfilSante.ADULTE_SAIN, IndiceQualiteAir.MOYEN,
                    "Vos activités habituelles restent possibles. Écoutez votre corps pendant un effort long."),
            new Conseil(ProfilSante.ADULTE_SAIN, IndiceQualiteAir.MAUVAIS,
                    "Réduisez les efforts intenses dehors si vos yeux piquent, si vous toussez ou si votre gorge est irritée."),
            new Conseil(ProfilSante.ADULTE_SAIN, IndiceQualiteAir.TRES_MAUVAIS,
                    "Préférez des sorties courtes et calmes. Reportez le sport intense et évitez les grands axes routiers."),
            new Conseil(ProfilSante.ADULTE_SAIN, IndiceQualiteAir.DANGEREUX,
                    "Réduisez les efforts dehors et évitez les grands axes. En cas de gêne respiratoire, demandez un avis médical."),
            new Conseil(ProfilSante.ASTHMATIQUE, IndiceQualiteAir.BON,
                    "Bon air : sortez normalement. Gardez votre traitement de secours avec vous, comme d'habitude."),
            new Conseil(ProfilSante.ASTHMATIQUE, IndiceQualiteAir.MOYEN,
                    "Sorties possibles. Ralentissez si vous toussez ou si votre respiration siffle, et gardez votre traitement de secours sur vous."),
            new Conseil(ProfilSante.ASTHMATIQUE, IndiceQualiteAir.MAUVAIS,
                    "Réduisez les efforts, surtout dehors. Suivez le plan prévu avec votre médecin et gardez votre traitement de secours sur vous."),
            new Conseil(ProfilSante.ASTHMATIQUE, IndiceQualiteAir.TRES_MAUVAIS,
                    "Évitez les efforts dehors et les grands axes. Si vos symptômes augmentent, contactez votre médecin."),
            new Conseil(ProfilSante.ASTHMATIQUE, IndiceQualiteAir.DANGEREUX,
                    "Évitez toute activité physique dehors. Si vous respirez mal malgré votre traitement, appelez les secours."),
            new Conseil(ProfilSante.ENFANT, IndiceQualiteAir.BON,
                    "Bon air : l'enfant peut jouer dehors normalement."),
            new Conseil(ProfilSante.ENFANT, IndiceQualiteAir.MOYEN,
                    "Jeux dehors possibles. Faites une pause si l'enfant tousse ou s'essouffle."),
            new Conseil(ProfilSante.ENFANT, IndiceQualiteAir.MAUVAIS,
                    "Préférez des jeux calmes et des sorties courtes, loin des routes. Surveillez la toux et l'essoufflement."),
            new Conseil(ProfilSante.ENFANT, IndiceQualiteAir.TRES_MAUVAIS,
                    "Limitez le temps dehors et évitez le sport en plein air. Consultez si l'enfant respire mal."),
            new Conseil(ProfilSante.ENFANT, IndiceQualiteAir.DANGEREUX,
                    "Évitez les activités physiques dehors. Si l'enfant a du mal à respirer, appelez les secours."),
            new Conseil(ProfilSante.PERSONNE_AGEE, IndiceQualiteAir.BON,
                    "Bon air : profitez de vos sorties habituelles."),
            new Conseil(ProfilSante.PERSONNE_AGEE, IndiceQualiteAir.MOYEN,
                    "Sorties possibles à votre rythme. Reposez-vous si vous êtes essoufflé."),
            new Conseil(ProfilSante.PERSONNE_AGEE, IndiceQualiteAir.MAUVAIS,
                    "Préférez des sorties brèves et peu fatigantes. En cas de palpitations ou d'essoufflement, demandez un avis médical."),
            new Conseil(ProfilSante.PERSONNE_AGEE, IndiceQualiteAir.TRES_MAUVAIS,
                    "Réduisez les efforts et évitez les grands axes aux heures de pointe. Demandez conseil à votre médecin en cas de gêne."),
            new Conseil(ProfilSante.PERSONNE_AGEE, IndiceQualiteAir.DANGEREUX,
                    "Évitez les efforts dehors. Douleur à la poitrine ou grande difficulté à respirer : appelez les secours."),
            new Conseil(ProfilSante.SPORTIF, IndiceQualiteAir.BON,
                    "Bon air : vous pouvez vous entraîner dehors normalement."),
            new Conseil(ProfilSante.SPORTIF, IndiceQualiteAir.MOYEN,
                    "Entraînement possible. Baissez l'intensité si vous toussez ou si votre gorge est irritée."),
            new Conseil(ProfilSante.SPORTIF, IndiceQualiteAir.MAUVAIS,
                    "Remplacez la séance intense par un effort court et modéré, loin des routes."),
            new Conseil(ProfilSante.SPORTIF, IndiceQualiteAir.TRES_MAUVAIS,
                    "Reportez l'entraînement intense dehors. Une activité légère à l'intérieur est préférable."),
            new Conseil(ProfilSante.SPORTIF, IndiceQualiteAir.DANGEREUX,
                    "Ne vous entraînez pas dehors aujourd'hui. Reposez-vous ou choisissez un effort léger à l'intérieur."));

    /** Conseil pour tout le monde (aucun critère), pour une tranche d'âge ou pour une situation. */
    private record ConseilPlus(SituationSante situation, Integer ageMin, Integer ageMax, IndiceQualiteAir niveau, String message) {
    }

    private static final String SOURCE_CONSEILS_PLUS = "Rédigé par MeteoSphere à partir des recommandations sanitaires publiques";
    private static final List<ConseilPlus> CONSEILS_PLUS = List.of(
            new ConseilPlus(null, null, null, IndiceQualiteAir.BON,
                    "L'air est bon : c'est le bon moment pour aérer votre logement une dizaine de minutes."),
            new ConseilPlus(null, null, null, IndiceQualiteAir.MOYEN,
                    "Aérez tôt le matin ou tard le soir, et préférez les rues calmes pour vos trajets."),
            new ConseilPlus(null, null, null, IndiceQualiteAir.MAUVAIS,
                    "Évitez les grands axes aux heures de pointe. Chez vous, n'ajoutez pas de fumée : ni tabac, ni encens, ni bougies."),
            new ConseilPlus(null, null, null, IndiceQualiteAir.TRES_MAUVAIS,
                    "Limitez vos sorties, loin des grands axes. Aérez peu de temps, quand la circulation est faible."),
            new ConseilPlus(null, null, null, IndiceQualiteAir.DANGEREUX,
                    "Restez à l'intérieur autant que possible et suivez les consignes des autorités."),
            new ConseilPlus(null, 0, 6, IndiceQualiteAir.BON,
                    "Le jeune enfant peut sortir et jouer dehors comme d'habitude."),
            new ConseilPlus(null, 0, 6, IndiceQualiteAir.MOYEN,
                    "Promenez le jeune enfant dans un parc plutôt que le long d'une route."),
            new ConseilPlus(null, 0, 6, IndiceQualiteAir.MAUVAIS,
                    "En poussette, éloignez-vous des voitures : l'enfant est à la hauteur des pots d'échappement."),
            new ConseilPlus(null, 0, 6, IndiceQualiteAir.TRES_MAUVAIS,
                    "Gardez les sorties du jeune enfant très courtes et surveillez sa respiration."),
            new ConseilPlus(null, 0, 6, IndiceQualiteAir.DANGEREUX,
                    "Gardez le jeune enfant à l'intérieur. S'il respire vite ou mal, appelez les secours."),
            new ConseilPlus(null, 7, 17, IndiceQualiteAir.BON,
                    "Sport et récréation dehors sans problème."),
            new ConseilPlus(null, 7, 17, IndiceQualiteAir.MOYEN,
                    "Sport possible : faites des pauses et buvez de l'eau."),
            new ConseilPlus(null, 7, 17, IndiceQualiteAir.MAUVAIS,
                    "Préférez un sport calme, et allez à l'école par les petites rues."),
            new ConseilPlus(null, 7, 17, IndiceQualiteAir.TRES_MAUVAIS,
                    "Demandez à faire le sport à l'intérieur aujourd'hui."),
            new ConseilPlus(null, 7, 17, IndiceQualiteAir.DANGEREUX,
                    "Pas de sport dehors aujourd'hui. Prévenez un adulte si vous toussez ou respirez mal."),
            new ConseilPlus(null, 18, 64, IndiceQualiteAir.BON,
                    "Marche, vélo ou course : toutes vos activités sont possibles dehors."),
            new ConseilPlus(null, 18, 64, IndiceQualiteAir.MOYEN,
                    "Pour vos trajets à pied ou à vélo, choisissez les rues peu fréquentées."),
            new ConseilPlus(null, 18, 64, IndiceQualiteAir.MAUVAIS,
                    "Décalez votre sport à un moment où l'air est meilleur, et laissez la voiture si possible."),
            new ConseilPlus(null, 18, 64, IndiceQualiteAir.TRES_MAUVAIS,
                    "Reportez le sport dehors et regroupez vos déplacements."),
            new ConseilPlus(null, 18, 64, IndiceQualiteAir.DANGEREUX,
                    "Évitez tout effort dehors et, si possible, travaillez à l'intérieur."),
            new ConseilPlus(null, 65, 120, IndiceQualiteAir.BON,
                    "Une marche quotidienne dehors est bonne pour vous aujourd'hui."),
            new ConseilPlus(null, 65, 120, IndiceQualiteAir.MOYEN,
                    "Sortez plutôt le matin, à votre rythme, et reposez-vous au besoin."),
            new ConseilPlus(null, 65, 120, IndiceQualiteAir.MAUVAIS,
                    "Faites vos courses en dehors des heures de pointe et évitez de porter lourd."),
            new ConseilPlus(null, 65, 120, IndiceQualiteAir.TRES_MAUVAIS,
                    "Demandez de l'aide pour vos courses et restez au calme."),
            new ConseilPlus(null, 65, 120, IndiceQualiteAir.DANGEREUX,
                    "Restez au calme à l'intérieur et gardez un téléphone près de vous."),
            new ConseilPlus(SituationSante.FEMME_ENCEINTE, null, null, IndiceQualiteAir.BON,
                    "Vous pouvez sortir et marcher normalement."),
            new ConseilPlus(SituationSante.FEMME_ENCEINTE, null, null, IndiceQualiteAir.MOYEN,
                    "Préférez marcher dans un parc, loin de la circulation."),
            new ConseilPlus(SituationSante.FEMME_ENCEINTE, null, null, IndiceQualiteAir.MAUVAIS,
                    "Évitez les grands axes et les lieux enfumés, et reposez-vous davantage."),
            new ConseilPlus(SituationSante.FEMME_ENCEINTE, null, null, IndiceQualiteAir.TRES_MAUVAIS,
                    "Limitez vos sorties et vos efforts. En cas de gêne, parlez-en à votre médecin ou à votre sage-femme."),
            new ConseilPlus(SituationSante.FEMME_ENCEINTE, null, null, IndiceQualiteAir.DANGEREUX,
                    "Restez à l'intérieur. Si vous respirez mal ou vous sentez mal, contactez rapidement un médecin."),
            new ConseilPlus(SituationSante.MALADIE_CARDIAQUE, null, null, IndiceQualiteAir.BON,
                    "Gardez vos activités habituelles, avec votre traitement comme prévu."),
            new ConseilPlus(SituationSante.MALADIE_CARDIAQUE, null, null, IndiceQualiteAir.MOYEN,
                    "Marchez sans forcer et arrêtez-vous si vous êtes essoufflé."),
            new ConseilPlus(SituationSante.MALADIE_CARDIAQUE, null, null, IndiceQualiteAir.MAUVAIS,
                    "Évitez les efforts et les montées. En cas de palpitations, demandez un avis médical."),
            new ConseilPlus(SituationSante.MALADIE_CARDIAQUE, null, null, IndiceQualiteAir.TRES_MAUVAIS,
                    "Évitez tout effort dehors et suivez bien votre traitement. En cas de gêne, appelez votre médecin."),
            new ConseilPlus(SituationSante.MALADIE_CARDIAQUE, null, null, IndiceQualiteAir.DANGEREUX,
                    "Restez au repos à l'intérieur. Douleur à la poitrine ou malaise : appelez les secours."),
            new ConseilPlus(SituationSante.TRAVAIL_DEHORS, null, null, IndiceQualiteAir.BON,
                    "Vous pouvez travailler dehors normalement."),
            new ConseilPlus(SituationSante.TRAVAIL_DEHORS, null, null, IndiceQualiteAir.MOYEN,
                    "Prévoyez des pauses loin de la circulation et des machines."),
            new ConseilPlus(SituationSante.TRAVAIL_DEHORS, null, null, IndiceQualiteAir.MAUVAIS,
                    "Faites les travaux les plus durs quand l'air est meilleur, et multipliez les pauses."),
            new ConseilPlus(SituationSante.TRAVAIL_DEHORS, null, null, IndiceQualiteAir.TRES_MAUVAIS,
                    "Demandez à réduire les efforts dehors. Un masque FFP2 bien ajusté filtre une partie des particules."),
            new ConseilPlus(SituationSante.TRAVAIL_DEHORS, null, null, IndiceQualiteAir.DANGEREUX,
                    "Demandez à reporter le travail dehors. S'il est indispensable : masque FFP2 et pauses à l'intérieur."));

    private final IHealthAdviceRepository healthAdviceRepository;
    private final IAirZoneRepository airZoneRepository;
    private final IPollutantRepository pollutantRepository;
    private final ITachePlanifieeRepository tachePlanifieeRepository;
    private final IAirReadingRepository airReadingRepository;

    private void creerConseilsPlus() {
        if (healthAdviceRepository.existsBySituationIsNotNull()) {
            return;
        }
        for (ConseilPlus c : CONSEILS_PLUS) {
            HealthAdvice conseil = new HealthAdvice();
            conseil.setSituation(c.situation());
            conseil.setAgeMin(c.ageMin());
            conseil.setAgeMax(c.ageMax());
            conseil.setNiveau(c.niveau());
            conseil.setMessage(c.message());
            conseil.setSource(SOURCE_CONSEILS_PLUS);
            healthAdviceRepository.save(conseil);
        }
    }

    /** Fréquences de départ ; ensuite, seul l'administrateur les change. */
    private void creerTaches() {
        LocalDateTime maintenant = LocalDateTime.now(ZoneId.systemDefault()).truncatedTo(ChronoUnit.SECONDS);
        for (NomTache nom : NomTache.values()) {
            if (tachePlanifieeRepository.existsById(nom)) {
                continue;
            }
            TachePlanifiee tache = new TachePlanifiee();
            tache.setNom(nom);
            tache.setIntervalle(nom.getIntervalleDepart());
            tache.setUnite(nom.getUniteDepart());
            tache.setHeure(nom.getHeureDepart());
            tache.setActive(true);
            tache.setProchaineExecution(switch (nom) {
                // Open-Meteo publie une valeur par heure : on la lit cinq minutes après
                case IMPORT_OPEN_METEO -> maintenant.truncatedTo(ChronoUnit.HOURS).plusHours(1).plusMinutes(5);
                case IMPORT_CONSEILS -> maintenant; // pour avoir des conseils dès le premier démarrage
                default -> tache.premiereExecution(maintenant);
            });
            tachePlanifieeRepository.save(tache);
        }
    }

    private void creerConseils() {
        if (healthAdviceRepository.existsByPollutantIsNull()) {
            return;
        }
        for (Conseil c : CONSEILS) {
            HealthAdvice conseil = new HealthAdvice();
            conseil.setProfil(c.profil());
            conseil.setNiveau(c.niveau());
            conseil.setMessage(c.message());
            conseil.setSource(SOURCE_CONSEILS);
            healthAdviceRepository.save(conseil);
        }
    }

    /**
     * Ne fait rien si un gouvernorat existe déjà : une zone supprimée par l'administrateur ne revient pas.
     * Une zone qui porte déjà le nom d'un gouvernorat est réutilisée et sa position corrigée.
     */
    @Transactional
    public void creer() {
        airReadingRepository.attendreVerrou(VERROU);
        creerConseils();
        creerConseilsPlus();
        creerTaches();
        if (airZoneRepository.existsByOrigine(OrigineZone.GOUVERNORAT)) {
            return;
        }
        // Zones créées avant l'ajout de l'origine
        airZoneRepository.findAll().stream().filter(z -> z.getOrigine() == null)
                .forEach(z -> z.setOrigine(OrigineZone.ADMIN));
        for (Gouvernorat g : GOUVERNORATS) {
            AirZone zone = airZoneRepository.findByNomIgnoreCase(g.nom()).stream().findFirst().orElseGet(AirZone::new);
            zone.setNom(g.nom());
            zone.setLatitude(g.latitude());
            zone.setLongitude(g.longitude());
            zone.setType(g.type());
            zone.setOrigine(OrigineZone.GOUVERNORAT);
            airZoneRepository.save(zone);
        }
        for (PolluantStandard p : POLLUANTS) {
            if (pollutantRepository.findBySymboleIgnoreCase(p.symbole()).isEmpty()) {
                Pollutant pollutant = new Pollutant();
                pollutant.setSymbole(p.symbole());
                pollutant.setNom(p.nom());
                pollutant.setUnite("µg/m3");
                pollutant.setSeuilAlerte(p.seuil());
                pollutant.setEffetsSante(p.effets());
                pollutantRepository.save(pollutant);
            }
        }
        log.info("[DEMARRAGE] {} gouvernorats et {} polluants prets", GOUVERNORATS.size(), POLLUANTS.size());
    }
}
