package org.datavoice.recordingmanager.repository;

import org.datavoice.recordingmanager.entity.ApplicationErrorLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Provides persistence for unexpected application error diagnostics.
 *
 * @author Brandon N
 */
@Repository
public interface ApplicationErrorLogRepository extends JpaRepository<ApplicationErrorLog, Long> {
}