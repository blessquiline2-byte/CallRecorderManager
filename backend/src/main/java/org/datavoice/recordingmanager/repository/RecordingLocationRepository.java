package org.datavoice.recordingmanager.repository;

import org.datavoice.recordingmanager.domain.EventType;
import org.datavoice.recordingmanager.entity.RecordingLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Provides database access to recording location points.
 *
 * @author Brandon N
 */
@Repository
public interface RecordingLocationRepository extends JpaRepository<RecordingLocation, Long> {

    /**
     * Finds a recording's location points ordered by event time from oldest to newest.
     *
     * @param recordingId identifier of the recording
     * @return the ordered location points
     */
    List<RecordingLocation> findByRecordingIdOrderByEventTimestampAsc(Long recordingId);

    /**
     * Finds a location point matching a recording, timestamp, and event type.
     *
     * @param recordingId identifier of the recording
     * @param eventTimestamp event time to match
     * @param eventType event type to match
     * @return the matching location, or an empty optional when none exists
     */
    Optional<RecordingLocation> findByRecordingIdAndEventTimestampAndEventType(
        Long recordingId, Instant eventTimestamp, EventType eventType);

    /**
     * Inserts a location point unless the recording, event type, and timestamp already exist.
     *
     * @param recordingId identifier of the recording
     * @param latitude location latitude
     * @param longitude location longitude
     * @param eventTimestamp event time associated with the location
     * @param eventType event type associated with the location
     * @return the number of rows inserted
     */
    @Modifying
    @Query(value = """
        INSERT INTO recording_locations (recording_id, latitude, longitude, event_timestamp, event_type)
        VALUES (:recordingId, :latitude, :longitude, :eventTimestamp, :eventType)
        ON CONFLICT (recording_id, event_type, event_timestamp) DO NOTHING
        """, nativeQuery = true)
    int insertIfAbsent(
        @Param("recordingId") Long recordingId,
        @Param("latitude") Double latitude,
        @Param("longitude") Double longitude,
        @Param("eventTimestamp") Instant eventTimestamp,
        @Param("eventType") String eventType);
}
