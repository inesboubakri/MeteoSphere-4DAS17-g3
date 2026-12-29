package tn.esprit.air_et_sante.service.impl;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.domain.enums.SourceReleve;
import tn.esprit.air_et_sante.repository.IAirZoneRepository;
import tn.esprit.air_et_sante.repository.IPollutantRepository;
import tn.esprit.air_et_sante.service.IAirReadingService;
import tn.esprit.air_et_sante.web.dto.AirReadingRequestDTO;
import tn.esprit.air_et_sante.web.dto.MeasurementEvent;

/** Un capteur (measurement.received) qui mesure un polluant connu crée un relevé, comme le ferait l'administrateur. */
@Slf4j
@Component
@RequiredArgsConstructor
public class MesureRecue {

    private static final double MAX = 100_000;

    private final IAirZoneRepository airZoneRepository;
    private final IPollutantRepository pollutantRepository;
    private final IAirReadingService airReadingService;

    /** Seulement les polluants. Le vent est gardé par VentMesure ; température, humidité… concernent Prévisions. */
    public void enregistrer(MeasurementEvent m) {
        if (m.type() == null || m.zoneId() == null || m.timestamp() == null
                || m.value() == null || !(m.value() >= 0 && m.value() <= MAX)) {
            return;
        }
        pollutantRepository.findAll().stream().filter(p -> compact(p.getSymbole()).equals(compact(m.type()))).findFirst()
                .ifPresent(polluant -> airZoneRepository.findAll().stream()
                        .filter(z -> z.getProprietaireId() == null && memeZone(z.getNom(), m.zoneId())).findFirst()
                        .ifPresentOrElse(zone -> airReadingService.creer(AirReadingRequestDTO.builder()
                                        .zoneId(zone.getIdZone()).pollutantId(polluant.getIdPollutant()).concentration(m.value())
                                        .dateMesure(LocalDateTime.ofInstant(m.timestamp(), ZoneId.systemDefault()))
                                        .source(SourceReleve.CAPTEUR).build()),
                                () -> log.info("Mesure ignorée, zone inconnue : {}", m.zoneId())));
    }

    /** « PM2.5 », « pm2_5 » et « pm25 » désignent le même polluant. */
    private static String compact(String texte) {
        return Textes.simplifier(texte).replace(" ", "");
    }

    /** Les autres services envoient un code (« TUN », « TUN-01 »), ici les zones ont un nom (« Tunis »). */
    static boolean memeZone(String nom, String zoneId) {
        return Textes.pareils(nom, zoneId) || code(nom).equals(zoneId.split("-")[0].trim().toUpperCase(Locale.ROOT));
    }

    private static String code(String nom) {
        String simple = compact(Textes.simplifier(nom).replaceFirst("^(le|la) ", ""));
        return simple.equals("sfax") ? "SFX" : simple.substring(0, Math.min(3, simple.length())).toUpperCase(Locale.ROOT);
    }
}
