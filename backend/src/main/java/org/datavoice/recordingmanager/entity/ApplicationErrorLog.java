package org.datavoice.recordingmanager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Stores a bounded diagnostic record for an unexpected server-side failure.
 *
 * @author Brandon N
 */
@Entity
@Table(name = "application_error_logs", indexes = {
        @Index(name = "idx_application_error_logs_session_time", columnList = "session_id, occurred_at"),
        @Index(name = "idx_application_error_logs_correlation_id", columnList = "correlation_id")
})
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApplicationErrorLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "exception_type", nullable = false, length = 255, updatable = false)
    private String exceptionType;

    @Column(name = "exception_message", length = 1000, updatable = false)
    private String message;

    @Column(name = "request_method", length = 16, updatable = false)
    private String requestMethod;

    @Column(name = "request_path", length = 512, updatable = false)
    private String requestPath;

    @Column(name = "correlation_id", length = 36, updatable = false)
    private String correlationId;

    @Column(name = "session_id", length = 255, updatable = false)
    private String sessionId;
}