package org.datavoice.recordingmanager.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Carries validated telephony event data submitted for recording ingestion.
 *
 * @author Brandon N
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventRequest {

    @NotBlank(message = "Event type is required")
    private String type;

    @NotBlank(message = "Session ID is required")
    private String sessionId;

    private String agentId;

    private String caller;

    private String callee;

    @NotNull(message = "Timestamp is required")
    private Instant timestamp;

    @Valid
    private LocationRequest location;

    /**
     * Carries optional geographic coordinates included with a telephony event.
     *
     * @author Brandon N
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LocationRequest {

        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0", message = "Latitude must be at least -90")
        @DecimalMax(value = "90.0", message = "Latitude must not exceed 90")
        private Double lat;

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0", message = "Longitude must be at least -180")
        @DecimalMax(value = "180.0", message = "Longitude must not exceed 180")
        private Double lon;
    }
}
