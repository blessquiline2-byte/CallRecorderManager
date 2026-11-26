package org.datavoice.recordingmanager.service;

import org.datavoice.recordingmanager.domain.EventType;
import org.datavoice.recordingmanager.domain.RecordingStatus;
import org.datavoice.recordingmanager.dto.EventRequest;
import org.datavoice.recordingmanager.entity.Recording;
import org.datavoice.recordingmanager.entity.RecordingLocation;
import org.datavoice.recordingmanager.exception.InvalidEventException;
import org.datavoice.recordingmanager.repository.RecordingLocationRepository;
import org.datavoice.recordingmanager.repository.RecordingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies event ordering, deduplication, and recording state transitions.
 *
 * @author Brandon N
 */
@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    private static final Instant START_TIME = Instant.parse("2026-11-13T08:21:32Z");
    private static final Instant STOP_TIME = Instant.parse("2026-11-13T08:29:05Z");
    private static final String SESSION_ID = "sess-123";

    @Mock
    private RecordingRepository recordingRepository;

    @Mock
    private RecordingLocationRepository recordingLocationRepository;

    @InjectMocks
    private EventService eventService;

    /**
     * Verifies that an ordered start and stop sequence completes a recording and calculates duration.
     */
    @Test
    void startThenStopCompletesRecordingWithChronologicalDuration() {
        Recording recording = recording(1L, START_TIME, null);
        when(recordingRepository.findBySessionId(SESSION_ID))
                .thenReturn(Optional.empty(), Optional.of(recording));

        eventService.processEvent(event("START", START_TIME, null));
        eventService.processEvent(event("STOP", STOP_TIME, null));

        assertEquals(RecordingStatus.COMPLETED, recording.getStatus());
        assertEquals(453L, recording.getDuration());
        assertEquals(STOP_TIME, recording.getEndTime());
    }

    /**
     * Verifies that a start event enriches a recording created by an earlier stop event.
     */
    @Test
    void stopBeforeStartIsEnrichedByLaterStart() {
        Recording incomplete = recording(1L, null, STOP_TIME);
        incomplete.setAgentId("unknown");
        incomplete.setCaller("unknown");
        incomplete.setCallee("unknown");
        incomplete.setStatus(RecordingStatus.INCOMPLETE);
        when(recordingRepository.findBySessionId(SESSION_ID))
                .thenReturn(Optional.empty(), Optional.of(incomplete));
        doAnswer(invocation -> {
            Recording saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        }).when(recordingRepository).save(any(Recording.class));

        eventService.processEvent(event("STOP", STOP_TIME, null));
        eventService.processEvent(event("START", START_TIME, null));

        assertEquals("agent-42", incomplete.getAgentId());
        assertEquals(RecordingStatus.COMPLETED, incomplete.getStatus());
        assertEquals(453L, incomplete.getDuration());
    }

    /**
     * Verifies that a retry can add a previously absent location without duplicating it.
     */
    @Test
    void retryCanAddLocationAfterLocationFreeDeliveryAndRemainsIdempotent() {
        Recording recording = recording(1L, START_TIME, null);
        when(recordingRepository.findBySessionId(SESSION_ID)).thenReturn(Optional.of(recording));
        when(recordingLocationRepository.findByRecordingIdAndEventTimestampAndEventType(
                1L, START_TIME, EventType.START))
                .thenReturn(Optional.empty(), Optional.of(RecordingLocation.builder().build()));

        eventService.processEvent(event("START", START_TIME, null));
        eventService.processEvent(event("START", START_TIME, location(-33.934, 18.861)));
        eventService.processEvent(event("START", START_TIME, location(-33.934, 18.861)));

        verify(recordingLocationRepository).insertIfAbsent(
                eq(1L), eq(-33.934), eq(18.861), eq(START_TIME), eq(EventType.START.name()));
    }

    /**
     * Verifies that duplicate start and stop deliveries do not duplicate saved data.
     */
    @Test
    void duplicateStartAndStopDeliveriesDoNotSaveRecordingsOrLocationsTwice() {
        Recording recording = recording(1L, START_TIME, STOP_TIME);
        recording.setStatus(RecordingStatus.COMPLETED);
        recording.setDuration(453L);
        when(recordingRepository.findBySessionId(SESSION_ID)).thenReturn(Optional.of(recording));
        when(recordingLocationRepository.findByRecordingIdAndEventTimestampAndEventType(
                1L, START_TIME, EventType.START))
                .thenReturn(Optional.empty(), Optional.of(RecordingLocation.builder().build()));
        when(recordingLocationRepository.findByRecordingIdAndEventTimestampAndEventType(
                1L, STOP_TIME, EventType.STOP))
                .thenReturn(Optional.empty(), Optional.of(RecordingLocation.builder().build()));

        eventService.processEvent(event("START", START_TIME, location(-33.934, 18.861)));
        eventService.processEvent(event("START", START_TIME, location(-33.934, 18.861)));
        eventService.processEvent(event("STOP", STOP_TIME, location(-33.937, 18.865)));
        eventService.processEvent(event("STOP", STOP_TIME, location(-33.937, 18.865)));

        verify(recordingRepository, never()).save(any(Recording.class));
        verify(recordingLocationRepository, times(1)).insertIfAbsent(
                1L, -33.934, 18.861, START_TIME, EventType.START.name());
        verify(recordingLocationRepository, times(1)).insertIfAbsent(
                1L, -33.937, 18.865, STOP_TIME, EventType.STOP.name());
        assertEquals(453L, recording.getDuration());
    }

    /**
     * Verifies that a stop event earlier than its start is rejected without modifying the record.
     */
    @Test
    void stopEarlierThanStartIsRejectedWithoutPersistingEndTimeOrLocation() {
        Recording recording = recording(1L, START_TIME, null);
        when(recordingRepository.findBySessionId(SESSION_ID)).thenReturn(Optional.of(recording));

        assertThrows(InvalidEventException.class,
                () -> eventService.processEvent(event("STOP", START_TIME.minusSeconds(1), location(1.0, 2.0))));

        assertNull(recording.getEndTime());
        assertNull(recording.getDuration());
        verify(recordingLocationRepository, never()).save(any(RecordingLocation.class));
    }

    /**
     * Verifies that a start event later than a received stop is rejected without enrichment.
     */
    @Test
    void startLaterThanPreviouslyReceivedStopIsRejectedWithoutEnrichment() {
        Recording incomplete = recording(1L, null, START_TIME);
        incomplete.setAgentId("unknown");
        incomplete.setCaller("unknown");
        incomplete.setCallee("unknown");
        incomplete.setStatus(RecordingStatus.INCOMPLETE);
        when(recordingRepository.findBySessionId(SESSION_ID)).thenReturn(Optional.of(incomplete));

        assertThrows(InvalidEventException.class,
                () -> eventService.processEvent(event("START", START_TIME.plusSeconds(1), null)));

        assertNull(incomplete.getStartTime());
        assertNull(incomplete.getDuration());
        assertEquals("unknown", incomplete.getAgentId());
    }

    /**
     * Creates a recording fixture with the supplied identifier and lifecycle timestamps.
     *
     * @param id recording identifier
     * @param startTime start timestamp, or {@code null} if not received
     * @param endTime stop timestamp, or {@code null} if not received
     * @return the configured recording fixture
     */
    private static Recording recording(Long id, Instant startTime, Instant endTime) {
        return Recording.builder()
                .id(id)
                .sessionId(SESSION_ID)
                .agentId("agent-42")
                .caller("+12025550123")
                .callee("+12025559876")
                .startTime(startTime)
                .endTime(endTime)
                .status(startTime == null ? RecordingStatus.INCOMPLETE : RecordingStatus.IN_PROGRESS)
                .build();
    }

    /**
     * Creates a lifecycle event fixture for the shared test session.
     *
     * @param type event type string
     * @param timestamp event timestamp
     * @param location optional location associated with the event
     * @return the configured event request
     */
    private static EventRequest event(String type, Instant timestamp, EventRequest.LocationRequest location) {
        return EventRequest.builder()
                .type(type)
                .sessionId(SESSION_ID)
                .agentId("agent-42")
                .caller("+12025550123")
                .callee("+12025559876")
                .timestamp(timestamp)
                .location(location)
                .build();
    }

    /**
     * Creates a location fixture with the supplied coordinates.
     *
     * @param latitude location latitude
     * @param longitude location longitude
     * @return the configured location request
     */
    private static EventRequest.LocationRequest location(double latitude, double longitude) {
        return EventRequest.LocationRequest.builder().lat(latitude).lon(longitude).build();
    }
}