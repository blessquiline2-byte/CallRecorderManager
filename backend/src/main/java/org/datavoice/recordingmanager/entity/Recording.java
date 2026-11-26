package org.datavoice.recordingmanager.entity;

import jakarta.persistence.*;
import lombok.*;
import org.datavoice.recordingmanager.domain.EventType;
import org.datavoice.recordingmanager.domain.RecordingStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Persists recording metadata, lifecycle state, locations, and tags.
 *
 * @author Brandon N
 */
@Entity
@Table(name = "recordings", indexes = {
    @Index(name = "idx_recordings_session_id", columnList = "sessionId", unique = true),
    @Index(name = "idx_recordings_agent_id", columnList = "agentId"),
    @Index(name = "idx_recordings_start_time", columnList = "startTime"),
    @Index(name = "idx_recordings_end_time", columnList = "endTime"),
    @Index(name = "idx_recordings_caller", columnList = "caller"),
    @Index(name = "idx_recordings_callee", columnList = "callee")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Recording {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String sessionId;

    @Column(nullable = false)
    private String agentId;

    @Column(nullable = false)
    private String caller;

    @Column(nullable = false)
    private String callee;

    private Instant startTime;

    private Instant endTime;

    private Long duration;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecordingStatus status;

    private String mediaPath;

    private String transcription;

    private String summary;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "recording", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RecordingLocation> locations = new ArrayList<>();

    @ManyToMany(mappedBy = "recordings", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @Builder.Default
    private List<Tag> tags = new ArrayList<>();

    /**
     * Initializes creation and update timestamps before the entity is first persisted.
     */
    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    /**
     * Refreshes the update timestamp before an existing entity is persisted.
     */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    /**
     * Associates a location with this recording and updates the relationship on the location.
     *
     * @param location location to associate
     */
    public void addLocation(RecordingLocation location) {
        locations.add(location);
        location.setRecording(this);
    }

    /**
     * Associates a tag with this recording and updates the inverse relationship.
     *
     * @param tag tag to associate
     */
    public void addTag(Tag tag) {
        tags.add(tag);
        tag.getRecordings().add(this);
    }

    /**
     * Removes a tag association from both sides of the relationship.
     *
     * @param tag tag to disassociate
     */
    public void removeTag(Tag tag) {
        tags.remove(tag);
        tag.getRecordings().remove(this);
    }

    /**
     * Calculates the elapsed whole seconds when both lifecycle timestamps are available.
     */
    public void calculateDuration() {
        if (startTime != null && endTime != null) {
            duration = java.time.Duration.between(startTime, endTime).getSeconds();
        } else {
            duration = null;
        }
    }
}
