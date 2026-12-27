
package tn.esprit.ingestion.client;

import tn.esprit.ingestion.domain.MonitoredZone;
import tn.esprit.ingestion.domain.Provider;

public interface WeatherProviderClient {

    String getTypeApi();

    String collect(Provider provider, MonitoredZone zone);
}
