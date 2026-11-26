package org.datavoice.recordingmanager.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/**
 * Provides full recording details, including locations, tags, and media state.
 *
 * @author Brandon N
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordingDetailDTO {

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
    private String transcription;
    private String summary;
    private Instant createdAt;
    private Instant updatedAt;
    private List<LocationDTO> locations;
    private List<TagDTO> tags;
}
