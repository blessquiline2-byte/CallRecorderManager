DELETE FROM recording_locations
WHERE id IN (
    SELECT id
    FROM (
        SELECT id,
               ROW_NUMBER() OVER (
                   PARTITION BY recording_id, event_type, event_timestamp
                   ORDER BY id
               ) AS duplicate_number
        FROM recording_locations
    ) ranked_locations
    WHERE duplicate_number > 1
);

CREATE UNIQUE INDEX uq_recording_locations_event_identity
    ON recording_locations (recording_id, event_type, event_timestamp);