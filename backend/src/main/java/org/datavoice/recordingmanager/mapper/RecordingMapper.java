package org.datavoice.recordingmanager.mapper;

import org.datavoice.recordingmanager.dto.*;
import org.datavoice.recordingmanager.entity.Recording;
import org.datavoice.recordingmanager.entity.RecordingLocation;
import org.datavoice.recordingmanager.entity.Tag;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Converts recording entities and related data into API response DTOs.
 *
 * @author Brandon N
 */
@Component
public class RecordingMapper {

    /**
     * Converts a recording entity to its list-view data transfer object.
     *
     * @param recording recording entity to map
     * @return the corresponding recording DTO
     */
    public RecordingDTO toDTO(Recording recording) {
        return RecordingDTO.builder()
                .id(recording.getId())
                .sessionId(recording.getSessionId())
                .agentId(recording.getAgentId())
                .caller(recording.getCaller())
                .callee(recording.getCallee())
                .startTime(recording.getStartTime())
                .endTime(recording.getEndTime())
                .duration(recording.getDuration())
                .status(recording.getStatus().name())
                .mediaAvailable(recording.getMediaPath() != null && !recording.getMediaPath().isEmpty())
                .createdAt(recording.getCreatedAt())
                .build();
    }

    /**
     * Converts a recording entity and its related data to a detail-view DTO.
     *
     * @param recording recording entity to map
     * @return the detailed recording DTO
     */
    public RecordingDetailDTO toDetailDTO(Recording recording) {
        List<LocationDTO> locations = recording.getLocations().stream()
                .map(this::locationToDTO)
                .collect(Collectors.toList());

        List<TagDTO> tags = recording.getTags().stream()
                .map(this::tagToDTO)
                .collect(Collectors.toList());

        return RecordingDetailDTO.builder()
                .id(recording.getId())
                .sessionId(recording.getSessionId())
                .agentId(recording.getAgentId())
                .caller(recording.getCaller())
                .callee(recording.getCallee())
                .startTime(recording.getStartTime())
                .endTime(recording.getEndTime())
                .duration(recording.getDuration())
                .status(recording.getStatus().name())
                .mediaAvailable(recording.getMediaPath() != null && !recording.getMediaPath().isEmpty())
                .transcription(recording.getTranscription())
                .summary(recording.getSummary())
                .createdAt(recording.getCreatedAt())
                .updatedAt(recording.getUpdatedAt())
                .locations(locations)
                .tags(tags)
                .build();
    }

    /**
     * Converts a list of recording entities to list-view DTOs.
     *
     * @param recordings recording entities to map
     * @return the corresponding recording DTOs
     */
    public List<RecordingDTO> toDTOList(List<Recording> recordings) {
        return recordings.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Converts a recording location entity to a location DTO.
     *
     * @param location location entity to map
     * @return the corresponding location DTO
     */
    private LocationDTO locationToDTO(RecordingLocation location) {
        return LocationDTO.builder()
                .id(location.getId())
                .latitude(location.getLatitude())
                .longitude(location.getLongitude())
                .eventTimestamp(location.getEventTimestamp())
                .eventType(location.getEventType().name())
                .build();
    }

    /**
     * Converts a tag entity to a tag DTO.
     *
     * @param tag tag entity to map
     * @return the corresponding tag DTO
     */
    private TagDTO tagToDTO(Tag tag) {
        return TagDTO.builder()
                .id(tag.getId())
                .name(tag.getName())
                .build();
    }
}
