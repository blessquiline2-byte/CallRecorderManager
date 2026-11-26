package org.datavoice.recordingmanager.service;

import lombok.RequiredArgsConstructor;
import org.datavoice.recordingmanager.domain.UserRole;
import org.datavoice.recordingmanager.dto.*;
import org.datavoice.recordingmanager.entity.Recording;
import org.datavoice.recordingmanager.entity.RecordingLocation;
import org.datavoice.recordingmanager.entity.Tag;
import org.datavoice.recordingmanager.exception.AccessDeniedException;
import org.datavoice.recordingmanager.exception.DuplicateResourceException;
import org.datavoice.recordingmanager.exception.InvalidSearchException;
import org.datavoice.recordingmanager.exception.ResourceNotFoundException;
import org.datavoice.recordingmanager.mapper.RecordingMapper;
import org.datavoice.recordingmanager.repository.RecordingLocationRepository;
import org.datavoice.recordingmanager.repository.RecordingRepository;
import org.datavoice.recordingmanager.repository.RecordingSpecifications;
import org.datavoice.recordingmanager.repository.TagRepository;
import org.datavoice.recordingmanager.security.SecurityContextHelper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Searches recordings and enforces ownership and tag-management permissions.
 *
 * @author Brandon N
 */
@Service
@RequiredArgsConstructor
public class RecordingService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "sessionId", "agentId", "caller", "callee", "startTime", "endTime", "duration", "status",
            "createdAt", "updatedAt");

    private final RecordingRepository recordingRepository;
    private final RecordingLocationRepository recordingLocationRepository;
    private final TagRepository tagRepository;
    private final RecordingMapper recordingMapper;
    private final SecurityContextHelper securityContextHelper;

    /**
     * Searches recordings by the supplied filters and returns a page of list-view DTOs.
     *
     * @param startDate inclusive ISO-8601 lower bound for recording start time
     * @param endDate inclusive ISO-8601 upper bound for recording start time
     * @param agentId agent identifier filter, ignored for agents in favor of their own identity
     * @param caller caller-number fragment filter
     * @param callee callee-number fragment filter
     * @param page zero-based page index
     * @param size page size, from 1 through 100
     * @param sort sort field and optional direction
     * @return the matching recordings and pagination metadata
     * @throws InvalidSearchException if pagination, dates, or sorting criteria are invalid
     * @throws AccessDeniedException if an agent identity is unavailable
     */
    @Transactional(readOnly = true)
    public PaginatedResponse<RecordingDTO> searchRecordings(
            String startDate,
            String endDate,
            String agentId,
            String caller,
            String callee,
            int page,
            int size,
            String sort) {

        if (page < 0) {
            throw new InvalidSearchException("page must not be negative");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidSearchException("size must be between 1 and " + MAX_PAGE_SIZE);
        }

        Sort sortObj = buildSort(sort);
        Pageable pageable = PageRequest.of(page, size, sortObj);

        // Build specification
        Specification<Recording> spec = Specification.where(null);

        // Enforce agent ownership for AGENT users
        String effectiveAgentId = agentId;
        UserRole userRole = securityContextHelper.getCurrentUserRole();
        if (userRole == UserRole.AGENT) {
            effectiveAgentId = securityContextHelper.getCurrentAgentId();
            if (effectiveAgentId == null || effectiveAgentId.isBlank()) {
                throw new AccessDeniedException("Agent identity is missing from the authenticated user");
            }
        }

        if (effectiveAgentId != null) {
            spec = spec.and(RecordingSpecifications.hasAgentId(effectiveAgentId));
        }
        if (caller != null && !caller.isBlank()) {
            spec = spec.and(RecordingSpecifications.hasCaller(caller));
        }
        if (callee != null && !callee.isBlank()) {
            spec = spec.and(RecordingSpecifications.hasCallee(callee));
        }

        Instant startInstant = parseDate(startDate, "startDate");
        Instant endInstant = parseDate(endDate, "endDate");
        if (startInstant != null && endInstant != null && startInstant.isAfter(endInstant)) {
            throw new InvalidSearchException("startDate must not be after endDate");
        }

        if (startInstant != null) {
            spec = spec.and(RecordingSpecifications.startTimeAfter(startInstant));
        }
        if (endInstant != null) {
            spec = spec.and(RecordingSpecifications.startTimeBefore(endInstant));
        }

        Page<Recording> recordingPage = recordingRepository.findAll(spec, pageable);

        List<RecordingDTO> content = recordingPage.getContent().stream()
                .map(recordingMapper::toDTO)
                .collect(Collectors.toList());

        return PaginatedResponse.<RecordingDTO>builder()
                .content(content)
                .page(recordingPage.getNumber())
                .size(recordingPage.getSize())
                .totalElements(recordingPage.getTotalElements())
                .totalPages(recordingPage.getTotalPages())
                .build();
    }

    /**
     * Loads a recording and its locations and tags for the detailed view.
     *
     * @param recordingId identifier of the recording to retrieve
     * @return the detailed recording DTO
     * @throws ResourceNotFoundException if the recording does not exist
     * @throws AccessDeniedException if the current agent is not assigned to the recording
     */
    @Transactional(readOnly = true)
    public RecordingDetailDTO getRecordingDetail(Long recordingId) {
        Recording recording = recordingRepository.findById(recordingId)
                .orElseThrow(() -> new ResourceNotFoundException("Recording not found with id: " + recordingId));

        // Check authorization
        checkRecordingAccess(recording);

        // Eager load locations and tags
        List<RecordingLocation> locations = recordingLocationRepository
                .findByRecordingIdOrderByEventTimestampAsc(recordingId);
        recording.setLocations(locations);

        return recordingMapper.toDetailDTO(recording);
    }

    /**
     * Adds a tag to a recording, creating the shared tag record when necessary.
     *
     * @param recordingId identifier of the recording to tag
     * @param request tag name to associate
     * @return the recording's updated tag list
     * @throws AccessDeniedException if the current user is not an administrator
     * @throws ResourceNotFoundException if the recording does not exist
     * @throws DuplicateResourceException if the tag is already associated with the recording
     */
    @Transactional
    public List<TagDTO> addTag(Long recordingId, TagRequest request) {
        // Only ADMIN can add tags
        if (securityContextHelper.getCurrentUserRole() != UserRole.ADMIN) {
            throw new AccessDeniedException("Only administrators can add tags");
        }

        Recording recording = recordingRepository.findById(recordingId)
                .orElseThrow(() -> new ResourceNotFoundException("Recording not found with id: " + recordingId));

        String tagName = request.getName().trim();
        String nameLower = tagName.toLowerCase(Locale.ROOT);

        // Check for duplicate tags on this recording
        boolean hasDuplicate = recording.getTags().stream()
                .anyMatch(tag -> nameLower.equals(tag.getNameLower()));
        if (hasDuplicate) {
            throw new DuplicateResourceException("Tag already exists on this recording: " + tagName);
        }

        // Find or create tag
        Tag tag = tagRepository.findByNameLower(nameLower)
                .orElseGet(() -> {
                    Tag newTag = Tag.builder()
                            .name(tagName)
                            .nameLower(nameLower)
                            .build();
                    return tagRepository.save(newTag);
                });

        recording.addTag(tag);
        recordingRepository.save(recording);

        return recording.getTags().stream()
                .map(t -> TagDTO.builder().id(t.getId()).name(t.getName()).build())
                .collect(Collectors.toList());
    }

    /**
     * Removes an existing tag association from a recording.
     *
     * @param recordingId identifier of the recording
     * @param tagId identifier of the tag to remove
     * @return the recording's updated tag list
     * @throws AccessDeniedException if the current user is not an administrator
     * @throws ResourceNotFoundException if the recording, tag, or association does not exist
     */
    @Transactional
    public List<TagDTO> removeTag(Long recordingId, Long tagId) {
        // Only ADMIN can remove tags
        if (securityContextHelper.getCurrentUserRole() != UserRole.ADMIN) {
            throw new AccessDeniedException("Only administrators can remove tags");
        }

        Recording recording = recordingRepository.findById(recordingId)
                .orElseThrow(() -> new ResourceNotFoundException("Recording not found with id: " + recordingId));

        Tag tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new ResourceNotFoundException("Tag not found with id: " + tagId));

        if (!recording.getTags().contains(tag)) {
            throw new ResourceNotFoundException("Tag is not associated with this recording");
        }

        recording.removeTag(tag);
        recordingRepository.save(recording);

        return recording.getTags().stream()
                .map(t -> TagDTO.builder().id(t.getId()).name(t.getName()).build())
                .collect(Collectors.toList());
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
     * Creates a sort order from an optional field and direction specification.
     *
     * @param sort field and optional direction, separated by a comma
     * @return requested sort order, or descending start time when omitted
     * @throws InvalidSearchException if the field or direction is unsupported
     */
    private Sort buildSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "startTime");
        }

        String[] parts = sort.split(",", -1);
        if (parts.length > 2) {
            throw new InvalidSearchException("sort must contain a field and optional direction");
        }

        String field = parts[0].trim();
        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length == 2) {
            String secondPart = parts[1].trim();
            try {
                if (field.equalsIgnoreCase("asc") || field.equalsIgnoreCase("desc")) {
                    direction = Sort.Direction.fromString(field);
                    field = secondPart;
                } else {
                    direction = Sort.Direction.fromString(secondPart);
                }
            } catch (IllegalArgumentException ex) {
                throw new InvalidSearchException("sort direction must be asc or desc");
            }
        }
        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            throw new InvalidSearchException("Unsupported sort field: " + field);
        }
        return Sort.by(direction, field);
    }

    /**
     * Parses a non-blank ISO-8601 timestamp search parameter.
     *
     * @param value timestamp text to parse
     * @param fieldName name used to identify the parameter in validation errors
     * @return parsed instant, or {@code null} when no value is supplied
     * @throws InvalidSearchException if the timestamp is not valid ISO-8601
     */
    private Instant parseDate(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException ex) {
            throw new InvalidSearchException(fieldName + " must be a valid ISO-8601 timestamp");
        }
    }
}
