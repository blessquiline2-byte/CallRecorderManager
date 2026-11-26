package org.datavoice.recordingmanager.service;

import lombok.RequiredArgsConstructor;
import org.datavoice.recordingmanager.entity.ApplicationErrorLog;
import org.datavoice.recordingmanager.repository.ApplicationErrorLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Persists safe, searchable diagnostics for unexpected API failures.
 *
 * @author Brandon N
 */
@Service
@RequiredArgsConstructor
public class ErrorLoggingService implements UnexpectedErrorLogger {

    private static final int MESSAGE_MAX_LENGTH = 1000;

    private final ApplicationErrorLogRepository repository;

    /**
     * Writes an unexpected error record in a transaction independent of the failed request transaction.
     *
     * @param exception unexpected application failure
     * @param correlationId identifier assigned to the HTTP request
     * @param sessionId telephony recording session identifier, when available
     * @param requestMethod HTTP method that failed
     * @param requestPath request path without query parameters
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Override
    public void logUnexpectedError(Exception exception, String correlationId, String sessionId,
                                   String requestMethod, String requestPath) {
        ApplicationErrorLog errorLog = ApplicationErrorLog.builder()
                .occurredAt(Instant.now())
                .exceptionType(truncate(exception.getClass().getName(), 255))
                .message(sanitizeMessage(exception.getMessage()))
                .requestMethod(truncate(requestMethod, 16))
                .requestPath(truncate(requestPath, 512))
                .correlationId(truncate(correlationId, 36))
                .sessionId(truncate(sessionId, 255))
                .build();

        repository.save(errorLog);
    }

    private String sanitizeMessage(String message) {
        if (message == null) {
            return null;
        }

        String sanitized = message.replaceAll("[\\r\\n\\t]", " ")
                .replaceAll("(?i)(authorization|password|token|secret)\\s*[:=]\\s*(?:bearer\\s+)?[^\\s,;]+",
                        "$1=[REDACTED]")
                .trim();
        return truncate(sanitized, MESSAGE_MAX_LENGTH);
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}