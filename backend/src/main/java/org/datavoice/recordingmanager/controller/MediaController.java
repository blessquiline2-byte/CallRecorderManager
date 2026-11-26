package org.datavoice.recordingmanager.controller;

import lombok.RequiredArgsConstructor;
import org.datavoice.recordingmanager.entity.Recording;
import org.datavoice.recordingmanager.exception.ResourceNotFoundException;
import org.datavoice.recordingmanager.repository.RecordingRepository;
import org.datavoice.recordingmanager.service.MediaService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Exposes recording audio upload and retrieval endpoints.
 *
 * @author Brandon N
 */
@RestController
@RequestMapping("/api/recordings")
@RequiredArgsConstructor
public class MediaController {

    private final MediaService mediaService;
    private final RecordingRepository recordingRepository;

    /**
     * Uploads audio media for the specified recording.
     *
     * @param recordingId identifier of the recording receiving the media
     * @param file uploaded audio file
     * @return an empty successful response
     */
    @PostMapping("/{recordingId}/media")
    public ResponseEntity<Void> uploadMedia(
            @PathVariable Long recordingId,
            @RequestParam("file") MultipartFile file) {
        mediaService.uploadMedia(recordingId, file);
        return ResponseEntity.ok().build();
    }

    /**
     * Retrieves a recording's media with its detected content type and inline filename.
     *
     * @param recordingId identifier of the recording whose media is requested
     * @return the media resource response
     */
    @GetMapping("/{recordingId}/media")
    public ResponseEntity<Resource> getMedia(@PathVariable Long recordingId) {
        Resource resource = mediaService.getMedia(recordingId);

        Recording recording = recordingRepository.findById(recordingId)
                .orElseThrow(() -> new ResourceNotFoundException("Recording not found"));

        String contentType = mediaService.getContentType(recording.getMediaPath());

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + recording.getMediaPath() + "\"")
                .body(resource);
    }
}
