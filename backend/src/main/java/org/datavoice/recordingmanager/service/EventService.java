package org.datavoice.recordingmanager.service;

import lombok.RequiredArgsConstructor;
import org.datavoice.recordingmanager.domain.EventType;
import org.datavoice.recordingmanager.domain.RecordingStatus;
import org.datavoice.recordingmanager.dto.EventRequest;
import org.datavoice.recordingmanager.entity.Recording;
import org.datavoice.recordingmanager.entity.RecordingLocation;
import org.datavoice.recordingmanager.exception.InvalidEventException;
import org.datavoice.recordingmanager.repository.RecordingLocationRepository;
import org.datavoice.recordingmanager.repository.RecordingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Applies idempotent START and STOP events to recording state and locations.
 *
 * @author Brandon N
 */
@Service
@RequiredArgsConstructor
public class EventService {

    private final RecordingRepository recordingRepository;
    private final RecordingLocationRepository recordingLocationRepository;

    /**
     * Applies a start or stop event to recording data and any supplied location.
     *
     * @param request event details to process
     * @throws InvalidEventException if the event type or timing is invalid
     */
    @Transactional
    public void processEvent(EventRequest request) {
        EventType eventType = parseEventType(request.getType());

        switch (eventType) {
            case START -> processStartEvent(request);
            case STOP -> processStopEvent(request);
        }
    }

    /**
     * Creates or enriches a recording from a start event, ignoring duplicate start data.
     *
     * @param request start event details
     * @throws InvalidEventException if its timestamp is after an existing stop timestamp
     */
    private void processStartEvent(EventRequest request) {
        Optional<Recording> existing = recordingRepository.findBySessionId(request.getSessionId());

        if (existing.isPresent()) {
            Recording recording = existing.get();
            // Duplicate START: no-op if recording already has valid start data
            if (recording.getStartTime() != null) {
                // Store location if provided and not duplicate
                storeLo cationIfNew(recording, request, EventType.START);
                return;
            }
            // Recording exists but has no startTime (e.g., STOP arrived first)
            // Enrich with START data
            if (recording.getEndTime() != null && request.getTimestamp().isAfter(recording.getEndTime())) {
                throw new InvalidEventException("START timestamp must not be after the existing STOP timestamp");
            }
            recording.setAgentId(request.getAgentId());
            recording.setCaller(request.getCaller());
            recording.setCallee(request.getCallee());
            recording.setStartTime(request.getTimestamp());
            recording.calculateDuration();
            updateStatus(recording);
            storeLocationIfNew(recording, request, EventType.START);
            recordingRepository.save(recording);
        } else {
            // Create new recording
            Recording recording = Recording.builder()
                    .sessionId(request.getSessionId())
                    .agentId(request.getAgentId())
                    .caller(request.getCaller())
                    .callee(request.getCallee())
                    .startTime(request.getTimestamp())
                    .status(RecordingStatus.IN_PROGRESS)
                    .build();

            recordingRepository.save(recording);
            storeLocationIfNew(recording, request, EventType.START);
        }
    }

    /**
     * Completes an existing recording or creates an incomplete record for an early stop event.
     *
     * @param request stop event details
     * @throws InvalidEventException if its timestamp is before an existing start timestamp
     */
    private void processStopEvent(EventRequest request) {
        Optional<Recording> existing = recordingRepository.findBySessionId(request.getSessionId());

        if (existing.isPresent()) {
            Recording recording = existing.get();
            // Duplicate STOP: no-op if endTime already set
            if (recording.getEndTime() != null) {
                storeLocationIfNew(recording, request, EventType.STOP);
                return;
            }
            if (recording.getStartTime() != null && request.getTimestamp().isBefore(recording.getStartTime())) {
                throw new InvalidEventException("STOP timestamp must not be before the existing START timestamp");
            }
            recording.setEndTime(request.getTimestamp());
            recording.calculateDuration();
            updateStatus(recording);
            storeLocationIfNew(recording, request, EventType.STOP);
            recordingRepository.save(recording);
        } else {
            // STOP before START: create INCOMPLETE recording
            Recording recording = Recording.builder()
                    .sessionId(request.getSessionId())
                    .agentId("unknown")
                    .caller("unknown")
                    .callee("unknown")
                    .endTime(request.getTimestamp())
                    .status(RecordingStatus.INCOMPLETE)
                    .build();

            recordingRepository.save(recording);
            storeLocationIfNew(recording, request, EventType.STOP);
        }
    }

    /**
     * Persists the event location unless it is absent or already recorded for this event.
     *
     * @param recording recording associated with the location
     * @param request event containing the optional location and timestamp
     * @param eventType type of event associated with the location
     */
    private void storeLocationIfNew(Recording recording, EventRequest request, EventType eventType) {
        if (request.getLocation() == null) {
            return;
        }

        // Check if a location with the same timestamp and event type already exists
        Optional<RecordingLocation> existingLocation = recordingLocationRepository
                .findByRecordingIdAndEventTimestampAndEventType(
                        recording.getId(),
                        request.getTimestamp(),
                        eventType
                );

        if (existingLocation.isEmpty()) {
            recordingLocationRepository.insertIfAbsent(
                    recording.getId(),
                    request.getLocation().getLat(),
                    request.getLocation().getLon(),
                    request.getTimestamp(),
                    eventType.name()
            );
        }
    }

    /**
     * Sets the recording status based on whether its start and stop times are present.
     *
     * @param recording recording whose status to update
     */
    private void updateStatus(Recording recording) {
        if (recording.getStartTime() != null && recording.getEndTime() != null) {
            recording.setStatus(RecordingStatus.COMPLETED);
        } else if (recording.getStartTime() != null) {
            recording.setStatus(RecordingStatus.IN_PROGRESS);
        } else {
            recording.setStatus(RecordingStatus.INCOMPLETE);
        }
    }

    /**
     * Converts an event type string to its corresponding enum value.
     *
     * @param type event type supplied by the request
     * @return the parsed event type
     * @throws InvalidEventException if the string does not name a supported event type
     */
    private EventType parseEventType(String type) {
        try {
            return EventType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidEventException("Invalid event type: " + type);
        }
    }
}
