package tn.esprit.air_et_sante.service.observer;

import tn.esprit.air_et_sante.domain.AirReading;

/**
 * Patron GoF : OBSERVER.
 * Interface commune à tous les observateurs notifies quand la qualite de l'air
 * d'une zone change (seuil depasse, retour a la normale).
 */
public interface IAirReadingObserver {

    void onSeuilDepasse(AirReading airReading);

    void onRetourNormale(AirReading airReading);
}
