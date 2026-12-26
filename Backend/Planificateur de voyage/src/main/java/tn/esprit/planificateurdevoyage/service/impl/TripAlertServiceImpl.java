package tn.esprit.planificateurdevoyage.service.impl;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.planificateurdevoyage.domain.TripAlert;
import tn.esprit.planificateurdevoyage.producer.TripAlertProducer;
import tn.esprit.planificateurdevoyage.repository.ITripAlertRepository;
import tn.esprit.planificateurdevoyage.service.ITripAlertService;
import tn.esprit.planificateurdevoyage.web.dto.TripWeatherAlertEvent;

@Service
@RequiredArgsConstructor
public class TripAlertServiceImpl implements ITripAlertService {

    private final ITripAlertRepository alertRepository;
    private final TripAlertProducer tripAlertProducer;

    @Override
    public void alerter(TripWeatherAlertEvent event) {
        // Prévisions publie toutes les heures : une alerte du même type pas encore lue est mise à jour, pas répétée
        TripAlert alerte = alertRepository.findFirstByTripIdAndTypeAlerteAndLueFalse(event.tripId(), event.typeAlerte())
                .orElseGet(TripAlert::new);
        alerte.setTripId(event.tripId());
        alerte.setUserId(event.userId());
        alerte.setTitreVoyage(event.titreVoyage());
        alerte.setDestination(event.destination());
        alerte.setTypeAlerte(event.typeAlerte());
        alerte.setSeverite(event.severite());
        alerte.setMessage(event.message());
        alerte.setDate(LocalDateTime.ofInstant(event.timestamp(), ZoneId.systemDefault()));
        alertRepository.save(alerte);
        tripAlertProducer.publier(event);
    }

    @Override
    public List<TripAlert> findByUserId(String userId) {
        return alertRepository.findTop20ByUserIdOrderByDateDesc(userId);
    }

    @Override
    public void marquerLues(String userId) {
        List<TripAlert> nouvelles = alertRepository.findByUserIdAndLueFalse(userId);
        nouvelles.forEach(a -> a.setLue(true));
        alertRepository.saveAll(nouvelles);
    }
}
