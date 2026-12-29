package tn.esprit.air_et_sante;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import tn.esprit.air_et_sante.consumer.ForecastConsumer;
import tn.esprit.air_et_sante.consumer.MeasurementConsumer;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.enums.SourceReleve;
import tn.esprit.air_et_sante.repository.IAirZoneRepository;
import tn.esprit.air_et_sante.repository.IPollutantRepository;
import tn.esprit.air_et_sante.service.IAirReadingService;
import tn.esprit.air_et_sante.service.impl.MesureRecue;
import tn.esprit.air_et_sante.service.impl.VentMesure;
import tn.esprit.air_et_sante.service.impl.VentRecu;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Messages RabbitMQ reçus de Prévisions, d'Ingestion et des stations. */
class EvenementsRecusTest {

    private final JsonMapper mapper = JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

    @Test
    void leVentDeForecastUpdatedEstGarde() {
        VentRecu ventRecu = new VentRecu();
        ForecastConsumer consumer = new ForecastConsumer(mapper, ventRecu);
        String message = "{\"cause\":\"IMPORT\",\"idForecast\":7,\"cityId\":1,\"ville\":\"Gabès\",\"dateCible\":\"%s\",\"vitesseVent\":%s}";
        consumer.recevoirNotification(message.formatted(LocalDateTime.now().withNano(0), 42.0));
        // une prévision pour dans deux jours et un message illisible ne remplacent pas le vent actuel
        consumer.recevoirNotification(message.formatted(LocalDateTime.now().plusDays(2).withNano(0), 90.0));
        consumer.recevoirNotification("pas du json");

        assertEquals(42.0, ventRecu.lire("Gabes").vitesseVent());
        assertNull(ventRecu.lire("Tunis"));
    }

    @Test
    void leVentMesureParIngestionEstGarde() {
        VentMesure vent = new VentMesure();
        MesureRecue polluants = mock(MesureRecue.class);
        MeasurementConsumer consumer = new MeasurementConsumer(mapper, polluants, vent);
        String message = "{\"source\":\"OPEN_METEO\",\"zoneId\":\"%s\",\"type\":\"%s\",\"value\":%s,\"timestamp\":\"%s\"}";
        Instant maintenant = Instant.now();
        consumer.recevoirNotification(message.formatted("SIL", "wind_speed", 7.2, maintenant));
        // une mesure plus ancienne, une température et un vent d'hier ne remplacent rien
        consumer.recevoirNotification(message.formatted("SIL", "wind_speed", 50, maintenant.minusSeconds(600)));
        consumer.recevoirNotification(message.formatted("SIL", "temperature", 15, maintenant));
        consumer.recevoirNotification(message.formatted("TUN", "wind_speed", 30, maintenant.minusSeconds(86_400)));

        assertEquals(7.2, vent.lire("Siliana").vitesseVent());
        assertNull(vent.lire("Tunis"));
        verify(polluants, times(4)).enregistrer(any()); // les polluants suivent toujours le même chemin
    }

    @Test
    void unPolluantMesureParUnCapteurCreeUnReleve() {
        IAirZoneRepository zones = mock(IAirZoneRepository.class);
        IPollutantRepository polluants = mock(IPollutantRepository.class);
        IAirReadingService releves = mock(IAirReadingService.class);
        when(zones.findAll()).thenReturn(List.of(zone(1L, "Tunis"), zone(2L, "Sfax"), zone(3L, "Le Kef")));
        Pollutant pm = new Pollutant();
        pm.setIdPollutant(5L);
        pm.setSymbole("PM2.5");
        when(polluants.findAll()).thenReturn(List.of(pm));
        MeasurementConsumer consumer = new MeasurementConsumer(mapper, new MesureRecue(zones, polluants, releves), new VentMesure());

        String message = "{\"source\":\"iot\",\"zoneId\":\"%s\",\"type\":\"%s\",\"value\":%s,\"timestamp\":\"2026-12-25T10:00:00Z\"}";
        consumer.recevoirNotification(message.formatted("SFX-01", "pm2_5", 80));
        consumer.recevoirNotification(message.formatted("KEF", "PM2.5", 12));
        verify(releves).creer(argThat(r -> r.getZoneId() == 2 && r.getPollutantId() == 5 && r.getConcentration() == 80
                && r.getSource() == SourceReleve.CAPTEUR));
        verify(releves).creer(argThat(r -> r.getZoneId() == 3));

        consumer.recevoirNotification(message.formatted("TUN", "temperature", 21));
        consumer.recevoirNotification(message.formatted("XXX", "pm2_5", 21));
        consumer.recevoirNotification(message.formatted("TUN", "pm2_5", -4));
        verify(releves, times(2)).creer(any());
    }

    private static AirZone zone(Long id, String nom) {
        AirZone z = new AirZone();
        z.setIdZone(id);
        z.setNom(nom);
        return z;
    }
}
