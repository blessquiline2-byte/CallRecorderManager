package org.datavoice.recordingmanager.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.datavoice.recordingmanager.dto.*;
import org.datavoice.recordingmanager.service.RecordingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Exposes recording search, detail, and tag management endpoints.
 *
 * @author Brandon N
 */
@RestController
@RequestMapping("/api/recordings")
@RequiredArgsConstructor
public class RecordingController {

    private final RecordingService recordingService;

    /**
     * Searches recordings using optional filters and pagination parameters.
     *
     * @param startDate inclusive lower bound for recording start time
     * @param endDate inclusive upper bound for recording start time
     * @param agentId agent identifier filter
     * @param caller caller-number filter
     * @param callee callee-number filter
     * @param page zero-based page index
     * @param size requested page size
     * @param sort sort field and optional direction
     * @return the matching recording page
     */
    @GetMapping
    public ResponseEntity<PaginatedResponse<RecordingDTO>> searchRecordings(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String agentId,
            @RequestParam(required = false) String caller,
            @RequestParam(required = false) String callee,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {

        PaginatedResponse<RecordingDTO> response = recordingService.searchRecordings(
                startDate, endDate, agentId, caller, callee, page, size, sort);
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves the detailed view of a recording.
     *
     * @param recordingId identifier of the recording to retrieve
     * @return the recording details
     */
    @GetMapping("/{recordingId}")
    public ResponseEntity<RecordingDetailDTO> getRecordingDetail(@PathVariable Long recordingId) {
        RecordingDetailDTO detail = recordingService.getRecordingDetail(recordingId);
        return ResponseEntity.ok(detail);
    }

    /**
     * Adds a tag to a recording.
     *
     * @param recordingId identifier of the recording to tag
     * @param request validated tag details
     * @return the recording's updated tag list
     */
    @PostMapping("/{recordingId}/tags")
    public ResponseEntity<List<TagDTO>> addTag(
            @PathVariable Long recordingId,
            @Valid @RequestBody TagRequest request) {
        List<TagDTO> tags = recordingService.addTag(recordingId, request);
        return ResponseEntity.ok(tags);
    }

    /**
     * Removes a tag association from a recording.
     *
     * @param recordingId identifier of the recording
     * @param tagId identifier of the tag to remove
     * @return the recording's updated tag list
     */
    @DeleteMapping("/{recordingId}/tags/{tagId}")
    public ResponseEntity<List<TagDTO>> removeTag(
            @PathVariable Long recordingId,
            @PathVariable Long tagId) {
        List<TagDTO> tags = recordingService.removeTag(recordingId, tagId);
        return ResponseEntity.ok(tags);
    }
}
