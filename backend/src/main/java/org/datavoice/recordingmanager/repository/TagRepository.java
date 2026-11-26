package org.datavoice.recordingmanager.repository;

import org.datavoice.recordingmanager.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Provides database access and normalized-name lookup for recording tags.
 *
 * @author Brandon N
 */
@Repository
public interface TagRepository extends JpaRepository<Tag, Long> {

    /**
     * Finds a tag by its normalized lowercase name.
     *
     * @param nameLower lowercase tag name to look up
     * @return the matching tag, or an empty optional when none exists
     */
    Optional<Tag> findByNameLower(String nameLower);

    /**
     * Checks whether a tag with the supplied normalized name exists.
     *
     * @param nameLower lowercase tag name to check
     * @return {@code true} when a matching tag exists
     */
    boolean existsByNameLower(String nameLower);
}
