package org.datavoice.recordingmanager.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Provides the summary fields displayed for a recording in search results.
 *
 * @author Brandon N
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordingDTO {

    private Long id;
    private String sessionId;
    private String agentId;
    private String caller;
    private String callee;
    private Instant startTime;
    private Instant endTime;
    private Long duration;
    private String status;
    private boolean mediaAvailable;
    private Instant createdAt;
}
