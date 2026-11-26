package org.datavoice.recordingmanager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.datavoice.recordingmanager.domain.UserRole;
import org.datavoice.recordingmanager.entity.Recording;
import org.datavoice.recordingmanager.exception.AccessDeniedException;
import org.datavoice.recordingmanager.exception.MediaUploadException;
import org.datavoice.recordingmanager.exception.ResourceNotFoundException;
import org.datavoice.recordingmanager.repository.RecordingRepository;
import org.datavoice.recordingmanager.security.SecurityContextHelper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Validates, stores, and retrieves recording audio on local disk.
 *
 * @author Brandon N
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MediaService {

    private final RecordingRepository recordingRepository;
    private final SecurityContextHelper securityContextHelper;

    @Value("${app.media.storage-path}")
    private String storagePath;

    @Value("${app.media.max-file-size}")
    private long maxFileSize;

    @Value("${app.media.allowed-formats}")
    private String allowedFormats;

    /**
     * Validates and stores audio media for a recording, then records its storage filename.
     *
     * @param recordingId identifier of the recording receiving the media
     * @param file uploaded media file
     * @throws ResourceNotFoundException if the recording does not exist
     * @throws AccessDeniedException if the current agent cannot access the recording
     * @throws MediaUploadException if the file is invalid or cannot be stored
     */
    @Transactional
    public void uploadMedia(Long recordingId, MultipartFile file) {
        Recording recording = recordingRepository.findById(recordingId)
                .orElseThrow(() -> new ResourceNotFoundException("Recording not found with id: " + recordingId));

        // Check authorization
        checkRecordingAccess(recording);

        // Validate file
        validateFile(file);

        // Generate safe filename
        String extension = getFileExtension(file.getOriginalFilename());
        String safeFilename = UUID.randomUUID() + "." + extension;

        try {
            // Create storage directory if it doesn't exist
            Path storageDir = Paths.get(storagePath);
            if (!Files.exists(storageDir)) {
                Files.createDirectories(storageDir);
            }

            // Save file
            Path targetPath = storageDir.resolve(safeFilename).normalize();
            Files.copy(file.getInputStream(), targetPath);

            // Update recording
            recording.setMediaPath(safeFilename);
            recordingRepository.save(recording);

            log.info("Media uploaded for recording {}: {}", recordingId, safeFilename);
        } catch (IOException e) {
            throw new MediaUploadException("Failed to upload media file", e);
        }
    }

    /**
     * Loads a recording's media file after verifying the caller's access.
     *
     * @param recordingId identifier of the recording whose media is requested
     * @return the readable media resource
     * @throws ResourceNotFoundException if the recording or its media file is unavailable
     * @throws AccessDeniedException if the current agent cannot access the recording
     * @throws MediaUploadException if the media resource cannot be loaded
     */
    public Resource getMedia(Long recordingId) {
        Recording recording = recordingRepository.findById(recordingId)
                .orElseThrow(() -> new ResourceNotFoundException("Recording not found with id: " + recordingId));

        // Check authorization
        checkRecordingAccess(recording);

        if (recording.getMediaPath() == null || recording.getMediaPath().isEmpty()) {
            throw new ResourceNotFoundException("No media file available for this recording");
        }

        Path filePath = Paths.get(storagePath).resolve(recording.getMediaPath()).normalize();
        Resource resource;

        try {
            resource = new UrlResource(filePath.toUri());
        } catch (MalformedURLException e) {
            throw new MediaUploadException("Failed to load media file");
        }

        if (!resource.exists() || !resource.isReadable()) {
            throw new ResourceNotFoundException("Media file not found on storage");
        }

        return resource;
    }

    /**
     * Checks the upload size, allowed extension, and filename safety constraints.
     *
     * @param file uploaded file to validate
     * @throws MediaUploadException if the file violates an upload constraint
     */
    private void validateFile(MultipartFile file) {
        // Check file size
        if (file.getSize() > maxFileSize) {
            throw new MediaUploadException("File size exceeds the maximum allowed size");
        }

        // Check file extension
        String extension = getFileExtension(file.getOriginalFilename());
        if (extension == null || !isAllowedFormat(extension)) {
            throw new MediaUploadException("File format not allowed. Allowed formats: " + allowedFormats);
        }

        // Check for path traversal
        if (file.getOriginalFilename() != null &&
                (file.getOriginalFilename().contains("..") || file.getOriginalFilename().contains("/"))) {
            throw new MediaUploadException("Invalid filename");
        }
    }

    /**
     * Extracts and lowercases the suffix after the final dot in a filename.
     *
     * @param filename filename to inspect
     * @return the lowercase extension, or {@code null} if none is present
     */
    private String getFileExtension(String filename) {
        if (filename == null || filename.lastIndexOf('.') == -1) {
            return null;
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * Checks whether an extension is included in the configured media formats.
     *
     * @param extension lowercase file extension to check
     * @return {@code true} when the extension is allowed
     */
    private boolean isAllowedFormat(String extension) {
        List<String> formats = Arrays.asList(allowedFormats.split(","));
        return formats.contains(extension);
    }

    /**
     * Ensures an agent only accesses recordings assigned to that agent.
     *
     * @param recording recording whose access is being checked
     * @throws AccessDeniedException if the current agent is not assigned to the recording
     */
    private void checkRecordingAccess(Recording recording) {
        UserRole userRole = securityContextHelper.getCurrentUserRole();
        if (userRole == UserRole.AGENT) {
            String agentId = securityContextHelper.getCurrentAgentId();
            if (!Objects.equals(recording.getAgentId(), agentId)) {
                throw new AccessDeniedException("You do not have access to this recording");
            }
        }
    }

    /**
     * Determines the media type from a filename extension.
     *
     * @param filename filename whose extension identifies the media type
     * @return the matching audio content type, or {@code application/octet-stream}
     */
    public String getContentType(String filename) {
        String extension = getFileExtension(filename);
        if (extension == null) {
            return "application/octet-stream";
        }
        return switch (extension) {
            case "mp3" -> "audio/mpeg";
            case "wav" -> "audio/wav";
            case "m4a" -> "audio/mp4";
            case "ogg" -> "audio/ogg";
            default -> "application/octet-stream";
        };
    }
}
