package tn.esprit.air_et_sante.web.dto;

import java.util.Map;

// Copie du JSON de Nominatim : pas de nom en pleine mer
public record NominatimResponse(String name, Map<String, String> address) {
}
