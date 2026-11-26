package org.datavoice.recordingmanager.repository;

import org.datavoice.recordingmanager.entity.Recording;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;

/**
 * Builds composable database predicates for recording search filters.
 *
 * @author Brandon N
 */
public class RecordingSpecifications {

    /**
     * Creates a predicate matching recordings for the supplied agent when specified.
     *
     * @param agentId agent identifier to match, or {@code null} to omit this filter
     * @return the agent identifier specification
     */
    public static Specification<Recording> hasAgentId(String agentId) {
        return (root, query, cb) ->
                agentId == null ? null : cb.equal(root.get("agentId"), agentId);
    }

    /**
     * Creates a predicate matching caller numbers containing the supplied text.
     *
     * @param caller caller-number fragment to match, or {@code null} to omit this filter
     * @return the caller specification
     */
    public static Specification<Recording> hasCaller(String caller) {
        return (root, query, cb) ->
                caller == null ? null : cb.like(root.get("caller"), "%" + caller + "%");
    }

    /**
     * Creates a predicate matching callee numbers containing the supplied text.
     *
     * @param callee callee-number fragment to match, or {@code null} to omit this filter
     * @return the callee specification
     */
    public static Specification<Recording> hasCallee(String callee) {
        return (root, query, cb) ->
                callee == null ? null : cb.like(root.get("callee"), "%" + callee + "%");
    }

    /**
     * Creates a predicate for recording start times at or after the supplied instant.
     *
     * @param startDate inclusive lower time bound, or {@code null} to omit this filter
     * @return the lower-bound specification
     */
    public static Specification<Recording> startTimeAfter(Instant startDate) {
        return (root, query, cb) ->
                startDate == null ? null : cb.greaterThanOrEqualTo(root.get("startTime"), startDate);
    }

    /**
     * Creates a predicate for recording start times at or before the supplied instant.
     *
     * @param endDate inclusive upper time bound, or {@code null} to omit this filter
     * @return the upper-bound specification
     */
    public static Specification<Recording> startTimeBefore(Instant endDate) {
        return (root, query, cb) ->
                endDate == null ? null : cb.lessThanOrEqualTo(root.get("startTime"), endDate);
    }
}
