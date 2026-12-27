
package tn.esprit.ingestion.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeasurementEventDTO {

    private String source;
    private String sourceId;
    private String zoneId;
    private String type;
    private Double value;
    private String unit;
    private String timestamp;
}
