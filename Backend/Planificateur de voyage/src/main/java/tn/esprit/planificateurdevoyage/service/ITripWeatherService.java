package tn.esprit.planificateurdevoyage.service;

import java.util.List;
import tn.esprit.planificateurdevoyage.domain.PackingItem;
import tn.esprit.planificateurdevoyage.web.dto.AirQualityChangedEvent;
import tn.esprit.planificateurdevoyage.web.dto.ForecastDto;
import tn.esprit.planificateurdevoyage.web.dto.ForecastUpdatedEvent;
import tn.esprit.planificateurdevoyage.web.dto.ShelterDto;
import tn.esprit.planificateurdevoyage.web.dto.TripWeatherEvaluation;
import tn.esprit.planificateurdevoyage.web.dto.VigilanceLevelChangedEvent;

public interface ITripWeatherService {
    List<ForecastDto> getTripWeather(String tripId);
    List<ShelterDto> getNearbyShelters(String tripId, double maxDistanceKm);
    List<PackingItem> generatePackingList(String tripId);
    TripWeatherEvaluation evaluateTripWeather(String tripId);

    void handleForecastUpdated(ForecastUpdatedEvent event);
    void handleVigilanceLevelChanged(VigilanceLevelChangedEvent event);
    void handleAirQualityChanged(AirQualityChangedEvent event);
}
