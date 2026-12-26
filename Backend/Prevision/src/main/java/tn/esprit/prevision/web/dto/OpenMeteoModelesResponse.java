package tn.esprit.prevision.web.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Réponse d'Open-Meteo pour plusieurs modèles : une liste par modèle, « temperature_2m_ecmwf_ifs025 », alignée sur « time ». */
public record OpenMeteoModelesResponse(Map<String, List<Object>> hourly, Map<String, List<Object>> daily) {

    public Map<LocalDateTime, Double> horaires(String modele) {
        return lire(hourly, "temperature_2m_" + modele, false);
    }

    public Map<LocalDateTime, Double> journalieres(String modele) {
        return lire(daily, "temperature_2m_max_" + modele, true);
    }

    private static Map<LocalDateTime, Double> lire(Map<String, List<Object>> bloc, String cle, boolean jour) {
        Map<LocalDateTime, Double> valeurs = new HashMap<>();
        if (bloc == null || !bloc.containsKey(cle)) {
            return valeurs;
        }
        List<Object> dates = bloc.get("time");
        for (int i = 0; i < dates.size(); i++) {
            if (bloc.get(cle).get(i) instanceof Number n) { // null : trou dans les données du modèle
                String date = dates.get(i).toString();
                valeurs.put(jour ? LocalDate.parse(date).atTime(12, 0) : LocalDateTime.parse(date), n.doubleValue());
            }
        }
        return valeurs;
    }
}
