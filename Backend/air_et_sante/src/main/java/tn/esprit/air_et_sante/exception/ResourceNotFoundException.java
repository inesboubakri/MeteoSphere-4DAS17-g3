package tn.esprit.air_et_sante.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String ressource, Object id) {
        super(ressource + " introuvable avec l'identifiant " + id);
    }
}