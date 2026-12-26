package tn.esprit.planificateurdevoyage.service.impl;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.planificateurdevoyage.domain.Activity;
import tn.esprit.planificateurdevoyage.domain.Destination;
import tn.esprit.planificateurdevoyage.domain.DestinationClimate;
import tn.esprit.planificateurdevoyage.domain.PackingItem;
import tn.esprit.planificateurdevoyage.domain.Trip;
import tn.esprit.planificateurdevoyage.domain.TripActivity;
import tn.esprit.planificateurdevoyage.domain.TripStop;
import tn.esprit.planificateurdevoyage.domain.enums.ActivityType;
import tn.esprit.planificateurdevoyage.domain.enums.DestinationType;
import tn.esprit.planificateurdevoyage.domain.enums.PackingCategory;
import tn.esprit.planificateurdevoyage.domain.enums.TripActivityStatus;
import tn.esprit.planificateurdevoyage.domain.enums.TripStatus;
import tn.esprit.planificateurdevoyage.exception.ResourceNotFoundException;
import tn.esprit.planificateurdevoyage.repository.IDestinationClimateRepository;
import tn.esprit.planificateurdevoyage.repository.IPackingItemRepository;
import tn.esprit.planificateurdevoyage.repository.ITripActivityRepository;
import tn.esprit.planificateurdevoyage.repository.ITripRepository;
import tn.esprit.planificateurdevoyage.repository.ITripStopRepository;
import tn.esprit.planificateurdevoyage.service.ITripAlertService;
import tn.esprit.planificateurdevoyage.service.ITripWeatherService;
import tn.esprit.planificateurdevoyage.web.dto.AirQualityChangedEvent;
import tn.esprit.planificateurdevoyage.web.dto.ForecastDto;
import tn.esprit.planificateurdevoyage.web.dto.ForecastUpdatedEvent;
import tn.esprit.planificateurdevoyage.web.dto.ShelterDto;
import tn.esprit.planificateurdevoyage.web.dto.TripWeatherAlertEvent;
import tn.esprit.planificateurdevoyage.web.dto.TripWeatherEvaluation;
import tn.esprit.planificateurdevoyage.web.dto.VigilanceLevelChangedEvent;

@Slf4j
@Service
@RequiredArgsConstructor
public class TripWeatherServiceImpl implements ITripWeatherService {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private final ITripRepository tripRepository;
    private final ITripStopRepository tripStopRepository;
    private final ITripActivityRepository tripActivityRepository;
    private final IPackingItemRepository packingItemRepository;
    private final IDestinationClimateRepository climateRepository;
    private final AppelsProteges appels;
    private final ITripAlertService tripAlertService;

    @Override
    public List<ForecastDto> getTripWeather(String tripId) {
        Trip trip = getTripOrThrow(tripId);
        List<TripStop> stops = tripStopRepository.findByTripIdOrderByOrdreAsc(tripId);
        List<ForecastDto> allForecasts = appels.previsions();
        if (allForecasts == null || allForecasts.isEmpty() || stops.isEmpty()) {
            return List.of();
        }
        return filterForecastsForTrip(trip, stops, allForecasts);
    }

    @Override
    public List<ShelterDto> getNearbyShelters(String tripId, double maxDistanceKm) {
        getTripOrThrow(tripId);
        if (maxDistanceKm <= 0) {
            throw new IllegalArgumentException("La distance maximale doit être positive");
        }
        List<TripStop> stops = tripStopRepository.findByTripIdOrderByOrdreAsc(tripId);
        List<ShelterDto> allShelters = appels.abris();
        if (allShelters == null || allShelters.isEmpty() || stops.isEmpty()) {
            return List.of();
        }

        Map<Long, ShelterDto> uniqueNearby = new LinkedHashMap<>();
        for (TripStop stop : stops) {
            Destination dest = stop.getDestination();
            if (dest == null || dest.getLatitude() == null || dest.getLongitude() == null) {
                continue;
            }
            for (ShelterDto shelter : allShelters) {
                if (shelter.latitude() == null || shelter.longitude() == null) {
                    continue;
                }
                if (Boolean.FALSE.equals(shelter.ouvert())) {
                    continue;
                }
                double distance = haversineKm(
                        dest.getLatitude(), dest.getLongitude(),
                        shelter.latitude(), shelter.longitude()
                );
                if (distance <= maxDistanceKm && shelter.idShelter() != null) {
                    uniqueNearby.putIfAbsent(shelter.idShelter(), shelter);
                }
            }
        }
        return new ArrayList<>(uniqueNearby.values());
    }

    @Override
    public List<PackingItem> generatePackingList(String tripId) {
        Trip trip = getTripOrThrow(tripId);
        List<TripStop> stops = tripStopRepository.findByTripIdOrderByOrdreAsc(tripId);
        List<PackingItem> existing = packingItemRepository.findByTripId(tripId);
        Set<String> existingNames = existing.stream()
                .map(PackingItem::getObjet)
                .filter(name -> name != null && !name.isBlank())
                .map(name -> name.toLowerCase(Locale.ROOT).trim())
                .collect(Collectors.toSet());

        List<PackingItem> created = new ArrayList<>();

        // Essentiels communs
        addIfMissing(created, existingNames, trip, "Pièce d'identité / Passeport",
                PackingCategory.DOCUMENTS, "Indispensable pour tout déplacement");
        addIfMissing(created, existingNames, trip, "Trousse de premiers secours",
                PackingCategory.SANTE, "Précaution générale de voyage");

        // Analyse des prévisions réelles si Prévisions est joignable
        boolean rainy = false;
        boolean hot = false;
        boolean cold = false;
        boolean windy = false;

        try {
            List<ForecastDto> allForecasts = appels.previsions();
            if (allForecasts != null && !stops.isEmpty()) {
                List<ForecastDto> matching = filterForecastsForTrip(trip, stops, allForecasts);
                for (ForecastDto f : matching) {
                    if (f.precipitation() != null && f.precipitation() >= 2.0) {
                        rainy = true;
                    }
                    Double temp = f.effectiveTemperature();
                    if (temp != null && temp >= 28.0) {
                        hot = true;
                    }
                    if (temp != null && temp <= 12.0) {
                        cold = true;
                    }
                    if (f.vitesseVent() != null && f.vitesseVent() >= 30.0) {
                        windy = true;
                    }
                }
            }
        } catch (FeignException | CallNotPermittedException e) {
            log.warn("Service PREVISION indisponible lors de la génération de la valise pour {} : {}",
                    tripId, e.getMessage());
        }

        // Complément via le climat mensuel et le type des destinations
        for (TripStop stop : stops) {
            Destination dest = stop.getDestination();
            if (dest == null) {
                continue;
            }
            if (dest.getType() == DestinationType.PLAGE) {
                hot = true;
                addIfMissing(created, existingNames, trip, "Maillot et serviette de plage",
                        PackingCategory.VETEMENTS, "Destination de type plage : " + dest.getNom());
            } else if (dest.getType() == DestinationType.DESERT) {
                hot = true;
                addIfMissing(created, existingNames, trip, "Gourde isotherme et foulard",
                        PackingCategory.SANTE, "Destination désertique : " + dest.getNom());
            } else if (dest.getType() == DestinationType.MONTAGNE) {
                cold = true;
                addIfMissing(created, existingNames, trip, "Chaussures de randonnée",
                        PackingCategory.VETEMENTS, "Destination montagne : " + dest.getNom());
            }

            if (dest.getId() != null && stop.getArrivee() != null) {
                int mois = stop.getArrivee().getMonthValue();
                List<DestinationClimate> climates = climateRepository.findByDestinationIdOrderByMoisAsc(dest.getId());
                for (DestinationClimate c : climates) {
                    if (c.getMois() != null && c.getMois() == mois) {
                        if (c.getPluieMoyenne() != null && c.getPluieMoyenne() >= 30.0) {
                            rainy = true;
                        }
                        if (c.getTemperatureMoyenne() != null && c.getTemperatureMoyenne() >= 26.0) {
                            hot = true;
                        }
                        if (c.getTemperatureMoyenne() != null && c.getTemperatureMoyenne() <= 14.0) {
                            cold = true;
                        }
                    }
                }
            }
        }

        if (rainy) {
            addIfMissing(created, existingNames, trip, "Imperméable",
                    PackingCategory.PLUIE, "Risque de pluie détecté sur le séjour");
            addIfMissing(created, existingNames, trip, "Parapluie compact",
                    PackingCategory.PLUIE, "Risque de pluie détecté sur le séjour");
        }
        if (hot) {
            addIfMissing(created, existingNames, trip, "Crème solaire SPF 50",
                    PackingCategory.PROTECTION_SOLAIRE, "Températures élevées ou fort ensoleillement");
            addIfMissing(created, existingNames, trip, "Lunettes de soleil et casquette",
                    PackingCategory.PROTECTION_SOLAIRE, "Protection contre la chaleur et les UV");
        }
        if (cold) {
            addIfMissing(created, existingNames, trip, "Veste chaude",
                    PackingCategory.VETEMENTS, "Températures fraîches prévues");
        }
        if (windy) {
            addIfMissing(created, existingNames, trip, "Coupe-vent",
                    PackingCategory.VETEMENTS, "Vent soutenu prévu durant le séjour");
        }

        return created;
    }

    @Override
    public TripWeatherEvaluation evaluateTripWeather(String tripId) {
        Trip trip = getTripOrThrow(tripId);
        List<TripStop> stops = tripStopRepository.findByTripIdOrderByOrdreAsc(tripId);
        List<ForecastDto> forecasts = getTripWeather(tripId);

        double score = computeWeatherScore(forecasts);
        trip.setScoreMeteo(score);
        Trip savedTrip = tripRepository.save(trip);

        double maxRain = forecasts.stream()
                .map(ForecastDto::precipitation)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(0.0);
        double maxWind = forecasts.stream()
                .map(ForecastDto::vitesseVent)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(0.0);

        List<TripActivity> replaced = new ArrayList<>();
        for (TripStop stop : stops) {
            List<TripActivity> activities = tripActivityRepository.findByStopId(stop.getId());
            for (TripActivity ta : activities) {
                Activity activity = ta.getActivity();
                if (activity == null || activity.getType() != ActivityType.EXTERIEUR) {
                    continue;
                }
                if (ta.getStatut() == TripActivityStatus.ANNULEE || ta.getStatut() == TripActivityStatus.REMPLACEE) {
                    continue;
                }
                double rainLimit = activity.getPluieMax() != null ? activity.getPluieMax() : 5.0;
                double windLimit = activity.getVentMax() != null ? activity.getVentMax() : 40.0;
                if ((maxRain > rainLimit || maxWind > windLimit) && ta.getAlternativePluie() != null) {
                    ta.setStatut(TripActivityStatus.REMPLACEE);
                    replaced.add(tripActivityRepository.save(ta));
                }
            }
        }

        boolean alertTriggered = score < 60.0 || maxRain >= 10.0 || maxWind >= 40.0;
        String riskLevel = resolveRiskLevel(score);
        String summary = buildSummary(score, maxRain, maxWind, replaced.size());

        if (alertTriggered) {
            String destinationName = stops.isEmpty() || stops.get(0).getDestination() == null
                    ? "Destination inconnue"
                    : stops.get(0).getDestination().getNom();
            tripAlertService.alerter(new TripWeatherAlertEvent(
                    savedTrip.getId(),
                    savedTrip.getUserId(),
                    savedTrip.getTitre(),
                    destinationName,
                    "METEO_DEGRADEE",
                    riskLevel,
                    summary,
                    score,
                    Instant.now()
            ));
        }

        return new TripWeatherEvaluation(savedTrip, score, alertTriggered, riskLevel, summary, forecasts, replaced);
    }

    @Override
    public void handleForecastUpdated(ForecastUpdatedEvent event) {
        double rain = event.precipitation() != null ? event.precipitation() : 0.0;
        double wind = event.vitesseVent() != null ? event.vitesseVent() : 0.0;
        Double temp = event.temperature();
        boolean severe = rain >= 10.0 || wind >= 40.0 || (temp != null && (temp >= 38.0 || temp <= 2.0));
        if (!severe) {
            return;
        }

        for (Trip trip : activeTrips()) {
            List<TripStop> stops = tripStopRepository.findByTripIdOrderByOrdreAsc(trip.getId());
            if (matchesDestination(stops, event.ville(), event.zoneId())) {
                double newScore = Math.max(10.0, computePenaltyScore(rain, wind, temp));
                trip.setScoreMeteo(newScore);
                tripRepository.save(trip);
                tripAlertService.alerter(new TripWeatherAlertEvent(
                        trip.getId(),
                        trip.getUserId(),
                        trip.getTitre(),
                        event.ville() != null ? event.ville() : event.zoneId(),
                        "FORECAST_UPDATED",
                        resolveRiskLevel(newScore),
                        "Prévision dégradée détectée (pluie=" + rain + "mm, vent=" + wind + "km/h)",
                        newScore,
                        Instant.now()
                ));
            }
        }
    }

    @Override
    public void handleVigilanceLevelChanged(VigilanceLevelChangedEvent event) {
        String level = event.newLevel().toUpperCase(Locale.ROOT);
        if (!"ORANGE".equals(level) && !"ROUGE".equals(level)) {
            return;
        }

        for (Trip trip : activeTrips()) {
            List<TripStop> stops = tripStopRepository.findByTripIdOrderByOrdreAsc(trip.getId());
            if (matchesDestination(stops, null, event.zoneId())) {
                tripAlertService.alerter(new TripWeatherAlertEvent(
                        trip.getId(),
                        trip.getUserId(),
                        trip.getTitre(),
                        event.zoneId(),
                        "VIGILANCE_" + level,
                        level,
                        "Alerte vigilance " + level + " sur la zone " + event.zoneId()
                                + (event.typeRisque() != null ? " (" + event.typeRisque() + ")" : ""),
                        trip.getScoreMeteo(),
                        Instant.now()
                ));
            }
        }
    }

    @Override
    public void handleAirQualityChanged(AirQualityChangedEvent event) {
        String indice = event.indice().toUpperCase(Locale.ROOT);
        if (!"MAUVAIS".equals(indice) && !"TRES_MAUVAIS".equals(indice) && !"DANGEREUX".equals(indice)) {
            return;
        }

        for (Trip trip : activeTrips()) {
            List<TripStop> stops = tripStopRepository.findByTripIdOrderByOrdreAsc(trip.getId());
            if (matchesDestination(stops, event.ville(), event.zoneId())) {
                tripAlertService.alerter(new TripWeatherAlertEvent(
                        trip.getId(),
                        trip.getUserId(),
                        trip.getTitre(),
                        event.ville() != null ? event.ville() : event.zoneId(),
                        "QUALITE_AIR_" + indice,
                        "DANGEREUX".equals(indice) ? "ROUGE" : "ORANGE",
                        "Qualité de l'air dégradée (" + indice + ") pour le voyage " + trip.getTitre(),
                        trip.getScoreMeteo(),
                        Instant.now()
                ));
            }
        }
    }

    private Trip getTripOrThrow(String tripId) {
        return tripRepository.findById(tripId)
                .orElseThrow(() -> new ResourceNotFoundException("Voyage introuvable : " + tripId));
    }

    private List<Trip> activeTrips() {
        return tripRepository.findAll().stream()
                .filter(t -> t.getStatut() != TripStatus.TERMINE && t.getStatut() != TripStatus.ANNULE)
                .toList();
    }

    private List<ForecastDto> filterForecastsForTrip(Trip trip, List<TripStop> stops, List<ForecastDto> allForecasts) {
        List<ForecastDto> byDestination = allForecasts.stream()
                .filter(f -> f.city() != null && matchesDestination(stops, f.city().nom(), f.city().zoneId()))
                .toList();
        if (trip.getDateDebut() == null || trip.getDateFin() == null) {
            return byDestination;
        }
        List<ForecastDto> byDate = byDestination.stream()
                .filter(f -> {
                    if (f.dateCible() == null) {
                        return false;
                    }
                    LocalDate target = f.dateCible().toLocalDate();
                    return !target.isBefore(trip.getDateDebut()) && !target.isAfter(trip.getDateFin());
                })
                .toList();
        return byDate.isEmpty() ? byDestination : byDate;
    }

    private boolean matchesDestination(List<TripStop> stops, String ville, String zoneId) {
        for (TripStop stop : stops) {
            Destination dest = stop.getDestination();
            if (dest == null || dest.getNom() == null) {
                continue;
            }
            String destNorm = normalize(dest.getNom());
            if (ville != null && !ville.isBlank()) {
                String villeNorm = normalize(ville);
                if (destNorm.equals(villeNorm) || destNorm.contains(villeNorm) || villeNorm.contains(destNorm)) {
                    return true;
                }
            }
            if (zoneId != null && !zoneId.isBlank()) {
                // Les codes de zone sont le début du nom (« TUN-01 » → Tunis), sauf Sfax (« SFX »)
                String code = normalize(zoneId).replaceFirst("-.*", "").replace("sfx", "sfax");
                if (!code.isEmpty() && destNorm.startsWith(code)) {
                    return true;
                }
            }
        }
        return false;
    }

    private String normalize(String value) {
        return Normalizer.normalize(value.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceFirst("^(le|la) ", "");
    }

    private void addIfMissing(List<PackingItem> created, Set<String> existingNames, Trip trip,
                              String objet, PackingCategory categorie, String raison) {
        String key = objet.toLowerCase(Locale.ROOT).trim();
        if (!existingNames.add(key)) {
            return;
        }
        PackingItem saved = packingItemRepository.save(PackingItem.builder()
                .objet(objet)
                .categorie(categorie)
                .raisonMeteo(raison)
                .coche(false)
                .trip(trip)
                .build());
        created.add(saved);
    }

    private double computeWeatherScore(List<ForecastDto> forecasts) {
        if (forecasts.isEmpty()) {
            return 75.0;
        }
        double total = 0.0;
        for (ForecastDto f : forecasts) {
            double rain = f.precipitation() != null ? f.precipitation() : 0.0;
            double wind = f.vitesseVent() != null ? f.vitesseVent() : 0.0;
            total += computePenaltyScore(rain, wind, f.effectiveTemperature());
        }
        return Math.round((total / forecasts.size()) * 10.0) / 10.0;
    }

    private double computePenaltyScore(double rain, double wind, Double temp) {
        double score = 100.0;
        if (rain > 0) {
            score -= Math.min(45.0, rain * 3.5);
        }
        if (wind > 20.0) {
            score -= Math.min(30.0, (wind - 20.0) * 1.2);
        }
        if (temp != null) {
            if (temp >= 38.0 || temp <= 2.0) {
                score -= 25.0;
            } else if (temp >= 32.0 || temp <= 8.0) {
                score -= 10.0;
            }
        }
        return Math.max(0.0, Math.min(100.0, score));
    }

    private String resolveRiskLevel(double score) {
        if (score < 40.0) {
            return "ROUGE";
        }
        if (score < 60.0) {
            return "ORANGE";
        }
        if (score < 80.0) {
            return "JAUNE";
        }
        return "VERT";
    }

    private String buildSummary(double score, double maxRain, double maxWind, int replacedCount) {
        return String.format(Locale.ROOT,
                "Score météo: %.1f/100 (pluie max: %.1f mm, vent max: %.1f km/h, activités basculées Plan B: %d)",
                score, maxRain, maxWind, replacedCount);
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(a));
    }
}
