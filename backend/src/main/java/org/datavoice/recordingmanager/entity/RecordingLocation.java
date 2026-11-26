package org.datavoice.recordingmanager.entity;

import jakarta.persistence.*;
import lombok.*;
import org.datavoice.recordingmanager.domain.EventType;

import java.time.Instant;

/**
 * Persists a geographic point associated with a recording event.
 *
 * @author Brandon N
 */
@Entity
@Table(name = "recording_locations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordingLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recording_id", nullable = false)
    private Recording recording;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(nullable = false)
    private Instant eventTimestamp;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventType eventType;
}
