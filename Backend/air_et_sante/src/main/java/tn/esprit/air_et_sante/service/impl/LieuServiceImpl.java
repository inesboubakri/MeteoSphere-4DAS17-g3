package tn.esprit.air_et_sante.service.impl;

import tn.esprit.air_et_sante.web.dto.VerificationZoneDTO;
import tn.esprit.air_et_sante.web.dto.LieuDTO;
import tn.esprit.air_et_sante.web.dto.GeocodageResponse;
import tn.esprit.air_et_sante.feignClient.GeocodageClient;
import java.util.HashSet;
import java.util.Arrays;
import feign.FeignException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.air_et_sante.config.CacheMemoire;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.SourceMasquee;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.domain.enums.TypeSourcePollution;
import tn.esprit.air_et_sante.feignClient.NominatimClient;
import tn.esprit.air_et_sante.feignClient.OverpassClient;
import tn.esprit.air_et_sante.repository.IPollutantRepository;
import tn.esprit.air_et_sante.repository.ISourceMasqueeRepository;
import tn.esprit.air_et_sante.service.IAirReadingService;
import tn.esprit.air_et_sante.service.IHealthAdviceService;
import tn.esprit.air_et_sante.service.ILieuService;
import tn.esprit.air_et_sante.service.strategy.CalculNiveauAir;
import tn.esprit.air_et_sante.service.strategy.NiveauAir;
import tn.esprit.air_et_sante.web.dto.MesureDTO;
import tn.esprit.air_et_sante.web.dto.NominatimResponse;
import tn.esprit.air_et_sante.web.dto.OverpassResponse;
import tn.esprit.air_et_sante.web.dto.PointDTO;
import tn.esprit.air_et_sante.web.dto.SourceProcheDTO;

@Service
@RequiredArgsConstructor
@Slf4j
public class LieuServiceImpl implements ILieuService {

    private static final int RAYON_METRES = 10_000;
    private static final int SOURCES_MAX = 10;
    private static final int LIEUX_MAX = 6;
    private static final int RAYON_NOM_KM = 50;
    private static final Set<String> MOTS_VAGUES = Set.of("gouvernorat", "delegation", "province", "region", "wilaya", "ville",
            "zone", "nord", "sud", "est", "ouest", "centre", "les", "des", "del", "the", "sidi", "ben", "bou");
    private static final Map<TypeSourcePollution, List<String>> EMISSIONS = Map.of(
            TypeSourcePollution.USINE, List.of("SO2", "NO2", "PM10", "PM2.5"),
            TypeSourcePollution.CENTRALE, List.of("NO2", "SO2", "CO", "PM2.5"),
            TypeSourcePollution.ROUTE, List.of("NO2", "CO", "PM10", "PM2.5"),
            TypeSourcePollution.PORT, List.of("SO2", "NO2", "PM2.5"),
            TypeSourcePollution.DECHARGE, List.of("PM10", "PM2.5"));
    private static final String REQUETE = """
            [out:json][timeout:20];
            (nwr%1$s["power"="plant"];nwr%1$s["man_made"="works"]["name"];nwr%1$s["industrial"]["name"];
            nwr%1$s["landuse"="industrial"]["name"];nwr%1$s["landuse"="landfill"];
            nwr%1$s["landuse"="port"]["name"];nwr%1$s["harbour"="yes"]["name"];);out tags center 200;
            way%1$s["highway"~"^(motorway|trunk)$"]["ref"];out tags center 40;
            """;

    private final NominatimClient nominatimClient;
    private final OverpassClient overpassClient;
    private final GeocodageClient geocodageClient;
    private final IAirReadingService airReadingService;
    private final IHealthAdviceService healthAdviceService;
    private final IPollutantRepository pollutantRepository;
    private final ISourceMasqueeRepository sourceMasqueeRepository;
    private final CalculNiveauAir calculNiveauAir;

    private final CacheMemoire<NominatimResponse> adresses = new CacheMemoire<>(500, Duration.ofDays(1));
    private final CacheMemoire<List<GeocodageResponse.Lieu>> lieux = new CacheMemoire<>(500, Duration.ofDays(1));
    private final CacheMemoire<List<SourceTrouvee>> sources = new CacheMemoire<>(200, Duration.ofDays(1));
    private long dernierAppelNominatim;

    private record SourceTrouvee(String osmId, String nom, TypeSourcePollution type, int importance,
                                 double latitude, double longitude, double distanceKm) {
    }

    private record Classement(TypeSourcePollution type, int importance) {
    }

    // ===================== Point cliqué =====================

    @Override
    public PointDTO decrire(double latitude, double longitude) {
        List<AirReading> releves = airReadingService.mesurer(latitude, longitude);
        Optional<NiveauAir> niveau = calculNiveauAir.calculer(releves, ProfilSante.ADULTE_SAIN);
        List<MesureDTO> mesures = releves.stream().map(r -> new MesureDTO(r.getPollutant().getSymbole(),
                r.getConcentration(), r.getPollutant().getUnite(), r.getIndice())).toList();
        return new PointDTO(nom(latitude, longitude), latitude, longitude,
                niveau.map(NiveauAir::niveau).orElse(null),
                niveau.map(n -> n.pire().getPollutant().getSymbole()).orElse(null),
                niveau.map(n -> n.pire().getDateMesure()).orElse(null),
                mesures, healthAdviceService.conseilDuJour(releves));
    }

    /** Nom du lieu, ou null en mer ou si le service ne répond pas : les mesures restent utiles sans lui. */
    private String nom(double latitude, double longitude) {
        return adresse(latitude, longitude).map(LieuServiceImpl::nomComplet).orElse(null);
    }

    private static String nomComplet(NominatimResponse reponse) {
        if (reponse.name() == null || reponse.name().isBlank()) {
            return null;
        }
        Map<String, String> adresse = reponse.address() == null ? Map.of() : reponse.address();
        String pays = adresse.get("country");
        boolean ajouterPays = pays != null && !"tn".equals(adresse.get("country_code")) && !pays.equals(reponse.name());
        return ajouterPays ? reponse.name() + ", " + pays : reponse.name();
    }

    /** Vide seulement si Nominatim ne répond pas. */
    private Optional<NominatimResponse> adresse(double latitude, double longitude) {
        String cle = cle(latitude, longitude);
        Optional<NominatimResponse> connue = adresses.lire(cle);
        if (connue.isPresent()) {
            return connue;
        }
        try {
            NominatimResponse reponse = demanderNom(latitude, longitude);
            if (reponse != null) {
                adresses.ecrire(cle, reponse);
            }
            return Optional.ofNullable(reponse);
        } catch (FeignException e) {
            log.warn("Nom du lieu indisponible : {}", e.getMessage());
            return Optional.empty();
        }
    }

    // ===================== Contrôle du lieu d'une zone =====================

    @Override
    public List<LieuDTO> chercher(String nom) {
        return geocoder(nom).orElse(List.of()).stream()
                .sorted(Comparator.comparing(l -> !"TN".equals(l.countryCode()))) // la Tunisie d'abord
                .limit(LIEUX_MAX)
                .map(l -> new LieuDTO(l.name(), l.admin1(), l.country(), l.latitude(), l.longitude())).toList();
    }

    @Override
    public VerificationZoneDTO reconnaitre(String nom, double latitude, double longitude) {
        Optional<NominatimResponse> adresse = adresse(latitude, longitude);
        if (adresse.isEmpty()) {
            return new VerificationZoneDTO(Map.of(), null);
        }
        String lieu = nomComplet(adresse.get());
        Map<String, String> details = adresse.get().address() == null ? Map.of() : adresse.get().address();
        // En mer, la carte ne donne rien ou seulement le pays
        if (lieu == null || adresse.get().name().equals(details.get("country"))) {
            return new VerificationZoneDTO(Map.of("latitude", "Aucun lieu connu ici (en mer ?) : choisissez un point sur la terre"), null);
        }
        Set<String> motsDuLieu = mots(adresse.get().name());
        // Le pays seul ne suffit pas : « asdf Tunisie » n'est pas un lieu
        details.forEach((type, valeur) -> {
            if (!type.startsWith("country") && !type.startsWith("ISO")) {
                motsDuLieu.addAll(mots(valeur));
            }
        });
        if (mots(nom).stream().anyMatch(motsDuLieu::contains)) {
            return new VerificationZoneDTO(Map.of(), lieu);
        }
        Optional<List<GeocodageResponse.Lieu>> homonymes = geocoder(nom.split(",")[0].trim());
        boolean proche = homonymes.isEmpty() || homonymes.get().stream()
                .anyMatch(l -> distanceKm(latitude, longitude, l.latitude(), l.longitude()) <= RAYON_NOM_KM);
        return proche ? new VerificationZoneDTO(Map.of(), lieu)
                : new VerificationZoneDTO(Map.of("nom", "Aucun lieu « " + nom + " » ici. Le nom doit contenir celui du lieu : " + lieu), lieu);
    }

    /** Vide seulement si le service ne répond pas. */
    private Optional<List<GeocodageResponse.Lieu>> geocoder(String nom) {
        String cle = nom.trim().toLowerCase(Locale.ROOT);
        Optional<List<GeocodageResponse.Lieu>> connus = lieux.lire(cle);
        if (connus.isPresent() || cle.length() < 2) {
            return connus.isPresent() ? connus : Optional.of(List.of());
        }
        try {
            GeocodageResponse reponse = geocodageClient.chercher(nom.trim());
            if (reponse == null) {
                return Optional.empty();
            }
            List<GeocodageResponse.Lieu> resultat = reponse.results() == null ? List.of() : reponse.results();
            lieux.ecrire(cle, resultat);
            return Optional.of(resultat);
        } catch (FeignException e) {
            log.warn("Recherche de lieu indisponible : {}", e.getMessage());
            return Optional.empty();
        }
    }

    /** Mots utiles d'un nom, sans accent ni majuscule. */
    private static Set<String> mots(String texte) {
        return Textes.simplifier(texte).isEmpty() ? new HashSet<>()
                : Arrays.stream(Textes.simplifier(texte).split(" ")).filter(m -> m.length() > 2 && !MOTS_VAGUES.contains(m))
                .collect(Collectors.toCollection(HashSet::new));
    }

    /** Nominatim est gratuit et demande de ne pas dépasser un appel par seconde. */
    private synchronized NominatimResponse demanderNom(double latitude, double longitude) {
        long attente = dernierAppelNominatim + 1000 - System.currentTimeMillis();
        if (attente > 0) {
            try {
                Thread.sleep(attente);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        dernierAppelNominatim = System.currentTimeMillis();
        return nominatimClient.trouverNom(latitude, longitude);
    }

    // ===================== Sources proches =====================

    @Override
    public List<SourceProcheDTO> sourcesProches(double latitude, double longitude, boolean avecMasquees) {
        String cle = cle(latitude, longitude);
        List<SourceTrouvee> trouvees = sources.lire(cle).orElseGet(() -> {
            List<SourceTrouvee> resultat = chercher(latitude, longitude);
            sources.ecrire(cle, resultat);
            return resultat;
        });
        Set<String> masquees = sourceMasqueeRepository.findAll().stream()
                .map(SourceMasquee::getOsmId).collect(Collectors.toSet());
        Map<String, Long> polluants = pollutantRepository.findAll().stream().collect(Collectors.toMap(
                p -> p.getSymbole().toUpperCase(Locale.ROOT), Pollutant::getIdPollutant, (a, b) -> a));
        return trouvees.stream()
                .filter(s -> avecMasquees || !masquees.contains(s.osmId()))
                .limit(SOURCES_MAX)
                .map(s -> new SourceProcheDTO(s.osmId(), s.nom(), s.type(), s.latitude(), s.longitude(), s.distanceKm(),
                        EMISSIONS.get(s.type()).stream().map(polluants::get).filter(Objects::nonNull).toList(),
                        masquees.contains(s.osmId())))
                .toList();
    }

    private List<SourceTrouvee> chercher(double latitude, double longitude) {
        String autour = String.format(Locale.ROOT, "(around:%d,%.5f,%.5f)", RAYON_METRES, latitude, longitude);
        List<SourceTrouvee> candidates = overpassClient.interroger(REQUETE.formatted(autour)).elements().stream()
                .map(e -> lire(e, latitude, longitude)).filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(SourceTrouvee::importance).reversed()
                        .thenComparingDouble(SourceTrouvee::distanceKm))
                .toList();
        List<SourceTrouvee> resultat = new ArrayList<>();
        for (SourceTrouvee candidate : candidates) {
            // Un même site est souvent dessiné en plusieurs morceaux
            if (resultat.stream().noneMatch(s -> memeNom(s.nom(), candidate.nom()))) {
                resultat.add(candidate);
            }
        }
        return resultat;
    }

    private SourceTrouvee lire(OverpassResponse.Element element, double latitude, double longitude) {
        Double lat = element.center() == null ? element.lat() : element.center().lat();
        Double lon = element.center() == null ? element.lon() : element.center().lon();
        Map<String, String> tags = element.tags();
        Classement classement = tags == null || lat == null || lon == null ? null : classer(tags);
        if (classement == null) {
            return null;
        }
        String nom = tags.getOrDefault("name:fr", tags.get("name"));
        if (tags.containsKey("highway")) {
            nom = "Route " + tags.getOrDefault("ref:fr", tags.get("ref"));
        } else if (nom == null) {
            nom = classement.type() == TypeSourcePollution.DECHARGE ? "Décharge" : "Centrale électrique";
        }
        double distance = Math.round(distanceKm(latitude, longitude, lat, lon) * 10) / 10.0;
        return new SourceTrouvee(element.type() + "/" + element.id(), nom, classement.type(), classement.importance(),
                lat, lon, distance);
    }

    /** OpenStreetMap contient aussi des parcs ou des ateliers : on ne garde que ce qui peut polluer l'air. */
    private static Classement classer(Map<String, String> tags) {
        String texte = String.join(" ", tags.getOrDefault("name", ""), tags.getOrDefault("name:fr", ""),
                tags.getOrDefault("name:en", ""), tags.getOrDefault("industrial", ""), tags.getOrDefault("product", ""),
                tags.getOrDefault("plant:source", "")).toLowerCase(Locale.ROOT);
        if (tags.containsKey("leisure") || texte.matches(
                ".*(parc municipal|jardin|garden|textile|couture|confection|clothes|solar|solaire|wind|éolien|hydro|nuclear|nucléaire).*")) {
            return null;
        }
        if (tags.containsKey("highway")) {
            return new Classement(TypeSourcePollution.ROUTE, 1);
        }
        if ("plant".equals(tags.get("power")) || texte.matches(".*(centrale|power plant|power station).*")) {
            return new Classement(TypeSourcePollution.CENTRALE, 4);
        }
        if ("landfill".equals(tags.get("landuse"))) {
            return new Classement(TypeSourcePollution.DECHARGE, 3);
        }
        if (tags.containsKey("harbour") || "port".equals(tags.get("landuse")) || "port".equals(tags.get("industrial"))) {
            boolean petit = tags.getOrDefault("seamark:harbour:category", "").matches(".*(fishing|marina|yacht).*");
            return new Classement(TypeSourcePollution.PORT, petit ? 1 : 3);
        }
        if (texte.matches(".*(chemical|chimique|chimie|cement|ciment|refiner|raffiner|steel|acier|sidér|phosph|engrais|fertili|acide|oil|gas|mine).*")) {
            return new Classement(TypeSourcePollution.USINE, 4);
        }
        return new Classement(TypeSourcePollution.USINE, "works".equals(tags.get("man_made")) ? 2 : 1);
    }

    private static boolean memeNom(String a, String b) {
        String x = a.toLowerCase(Locale.ROOT).trim();
        String y = b.toLowerCase(Locale.ROOT).trim();
        return x.startsWith(y) || y.startsWith(x);
    }

    static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * 6371 * Math.asin(Math.sqrt(a));
    }

    private static String cle(double latitude, double longitude) {
        return String.format(Locale.ROOT, "%.3f;%.3f", latitude, longitude);
    }

    @Override
    public void masquer(String osmId) {
        sourceMasqueeRepository.save(new SourceMasquee(osmId));
    }

    @Override
    public void afficher(String osmId) {
        sourceMasqueeRepository.deleteById(osmId);
    }
}
