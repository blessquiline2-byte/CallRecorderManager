package org.datavoice.recordingmanager.service;

import org.datavoice.recordingmanager.entity.ApplicationErrorLog;
import org.datavoice.recordingmanager.repository.ApplicationErrorLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;

/**
 * Verifies structured error-log persistence and isolated transaction configuration.
 *
 * @author Brandon N
 */
@ExtendWith(MockitoExtension.class)
class ErrorLoggingServiceTest {

    @Mock
    private ApplicationErrorLogRepository repository;

    /**
     * Verifies the failure context is safely bounded and stored with a timestamp.
     */
    @Test
    void storesSanitizedErrorDetailsAndRequestContext() throws Exception {
        ErrorLoggingService service = new ErrorLoggingService(repository);

        service.logUnexpectedError(new IllegalStateException(
                        "password=supersecret Authorization: Bearer abc123\nbackend failed"),
                "corr-123", "sess-456", "POST", "/api/events");

        ArgumentCaptor<ApplicationErrorLog> logCaptor = ArgumentCaptor.forClass(ApplicationErrorLog.class);
        verify(repository).save(logCaptor.capture());
        ApplicationErrorLog savedLog = logCaptor.getValue();
        assertEquals("sess-456", savedLog.getSessionId());
        assertEquals("corr-123", savedLog.getCorrelationId());
        assertEquals("POST", savedLog.getRequestMethod());
        assertEquals("/api/events", savedLog.getRequestPath());
        assertEquals(IllegalStateException.class.getName(), savedLog.getExceptionType());
        assertFalse(savedLog.getMessage().contains("supersecret"));
        assertFalse(savedLog.getMessage().contains("abc123"));
        assertFalse(savedLog.getMessage().contains("\n"));
        assertEquals("password=[REDACTED] Authorization=[REDACTED] backend failed", savedLog.getMessage());
        assertNotNull(savedLog.getOccurredAt());
    }

    /**
     * Verifies error records are written outside a failed application transaction.
     */
    @Test
    void writesErrorRecordInNewTransaction() throws Exception {
        Transactional transactional = ErrorLoggingService.class
                .getMethod("logUnexpectedError", Exception.class, String.class, String.class, String.class, String.class)
                .getAnnotation(Transactional.class);

        assertNotNull(transactional);
        assertEquals(Propagation.REQUIRES_NEW, transactional.propagation());
    }
}