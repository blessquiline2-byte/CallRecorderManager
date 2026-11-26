package org.datavoice.recordingmanager.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Exposes a persisted recording location and its associated event metadata.
 *
 * @author Brandon N
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocationDTO {

    private Long id;
    private Double latitude;
    private Double longitude;
    private Instant eventTimestamp;
    private String eventType;
}
