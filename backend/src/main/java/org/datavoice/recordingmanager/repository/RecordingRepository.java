package org.datavoice.recordingmanager.repository;

import org.datavoice.recordingmanager.entity.Recording;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

/**
 * Provides persistence and specification-based search for recordings.
 *
 * @author Brandon N
 */
@Repository
public interface RecordingRepository extends JpaRepository<Recording, Long>, JpaSpecificationExecutor<Recording> {

    /**
     * Finds a recording by its unique session identifier.
     *
     * @param sessionId session identifier to look up
     * @return the matching recording, or an empty optional when none exists
     */
    Optional<Recording> findBySessionId(String sessionId);

    /**
     * Retrieves a page of recordings assigned to the specified agent.
     *
     * @param agentId agent identifier to match
     * @param pageable page request and sorting configuration
     * @return the matching recording page
     */
    Page<Recording> findByAgentId(String agentId, Pageable pageable);

    /**
     * Retrieves a page of an agent's recordings within the specified start-time range.
     *
     * @param agentId agent identifier to match
     * @param startDate inclusive lower start-time bound
     * @param endDate inclusive upper start-time bound
     * @param pageable page request and sorting configuration
     * @return the matching recording page
     */
    Page<Recording> findByAgentIdAndStartTimeBetween(String agentId, Instant startDate, Instant endDate, Pageable pageable);

    /**
     * Checks whether a recording exists for the supplied session identifier.
     *
     * @param sessionId session identifier to check
     * @return {@code true} when a matching recording exists
     */
    boolean existsBySessionId(String sessionId);
}
