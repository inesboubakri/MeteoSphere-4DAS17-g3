package tn.esprit.air_et_sante.config;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Petit cache en mémoire : évite de redemander la même chose à un service gratuit. */
public class CacheMemoire<T> {

    private record Entree<T>(T valeur, Instant expiration) {
    }

    private final int taille;
    private final Duration duree;
    private final Map<String, Entree<T>> entrees = new LinkedHashMap<>();

    public CacheMemoire(int taille, Duration duree) {
        this.taille = taille;
        this.duree = duree;
    }

    public synchronized Optional<T> lire(String cle) {
        return Optional.ofNullable(entrees.get(cle))
                .filter(e -> e.expiration().isAfter(Instant.now())).map(Entree::valeur);
    }

    public synchronized void ecrire(String cle, T valeur) {
        entrees.remove(cle);
        if (entrees.size() >= taille) {
            entrees.remove(entrees.keySet().iterator().next()); // la plus ancienne
        }
        entrees.put(cle, new Entree<>(valeur, Instant.now().plus(duree)));
    }
}
