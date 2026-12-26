package tn.esprit.air_et_sante.web.dto;

import java.util.List;
import java.util.Map;

// Copie du JSON d'Overpass : un point a lat/lon, une surface a un centre
public record OverpassResponse(List<Element> elements) {

    public record Element(String type, Long id, Double lat, Double lon, Centre center, Map<String, String> tags) {
    }

    public record Centre(Double lat, Double lon) {
    }
}
