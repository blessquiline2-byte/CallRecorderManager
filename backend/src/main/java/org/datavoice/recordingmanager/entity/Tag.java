package org.datavoice.recordingmanager.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Persists a normalized tag shared by one or more recordings.
 *
 * @author Brandon N
 */
@Entity
@Table(name = "tags", indexes = {
    @Index(name = "idx_tags_name_lower", columnList = "nameLower")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "name_lower", nullable = false)
    private String nameLower;

    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
        name = "recording_tags",
        joinColumns = @JoinColumn(name = "tag_id"),
        inverseJoinColumns = @JoinColumn(name = "recording_id")
    )
    @Builder.Default
    private List<Recording> recordings = new ArrayList<>();

    /**
     * Initializes the normalized tag name before the entity is first persisted.
     */
    @PrePersist
    protected void onCreate() {
        if (nameLower == null && name != null) {
            nameLower = name.toLowerCase(Locale.ROOT);
        }
    }

    /**
     * Refreshes the normalized tag name before an existing entity is persisted.
     */
    @PreUpdate
    protected void onUpdate() {
        if (name != null) {
            nameLower = name.toLowerCase(Locale.ROOT);
        }
    }
}
