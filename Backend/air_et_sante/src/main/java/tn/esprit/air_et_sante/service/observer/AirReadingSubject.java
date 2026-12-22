package tn.esprit.air_et_sante.service.observer;

import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.domain.AirReading;

import java.util.ArrayList;
import java.util.List;

/**
 * Sujet observable (GoF Observer) : maintient la liste des observateurs
 * et les notifie lors des changements de la qualite de l'air.
 * Tous les beans IAirReadingObserver de Spring sont injectes automatiquement.
 */
@Component
public class AirReadingSubject {

    private final List<IAirReadingObserver> observers;

    public AirReadingSubject(List<IAirReadingObserver> observers) {
        this.observers = new ArrayList<>(observers);
    }

    public void notifierSeuilDepasse(AirReading airReading) {
        observers.forEach(o -> o.onSeuilDepasse(airReading));
    }

    public void notifierRetourNormale(AirReading airReading) {
        observers.forEach(o -> o.onRetourNormale(airReading));
    }
}
