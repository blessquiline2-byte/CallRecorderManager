package org.datavoice.recordingmanager.exception;

import org.datavoice.recordingmanager.dto.ErrorResponse;
import org.datavoice.recordingmanager.service.UnexpectedErrorLogger;
import org.datavoice.recordingmanager.web.RequestDiagnosticAttributes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Verifies safe API error responses and persistent diagnostics for unexpected failures.
 *
 * @author Brandon N
 */
@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @Mock
    private UnexpectedErrorLogger errorLoggingService;

    private GlobalExceptionHandler exceptionHandler;

    /**
     * Creates the handler with an isolated error logger for each test.
     */
    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler(errorLoggingService);
    }

    /**
     * Verifies unexpected failures are logged with their event session and request correlation details.
     */
    @Test
    void persistsUnexpectedFailureWithSessionAndCorrelationContext() {
        IllegalStateException exception = new IllegalStateException("database operation failed");
        MockHttpServletRequest request = requestWithDiagnostics("corr-123", "sess-456");

        ResponseEntity<ErrorResponse> response = exceptionHandler.handleGeneric(exception, request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("An unexpected error occurred", response.getBody().getMessage());
        verify(errorLoggingService).logUnexpectedError(
                exception, "corr-123", "sess-456", "POST", "/api/events");
    }

    /**
     * Verifies a failed database log write never replaces the generic server error response.
     */
    @Test
    void returnsOriginalServerFailureWhenErrorLogPersistenceFails() {
        doThrow(new IllegalStateException("database unavailable"))
                .when(errorLoggingService)
                .logUnexpectedError(org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());

        ResponseEntity<ErrorResponse> response = exceptionHandler.handleGeneric(
                new IllegalStateException("original failure"), requestWithDiagnostics("corr-123", "sess-456"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("An unexpected error occurred", response.getBody().getMessage());
    }

    /**
     * Verifies expected client errors are not persisted as major application failures.
     */
    @Test
    void doesNotPersistExpectedInvalidEventResponses() {
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleInvalidEvent(
                new InvalidEventException("unsupported event"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(errorLoggingService, never()).logUnexpectedError(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    private MockHttpServletRequest requestWithDiagnostics(String correlationId, String sessionId) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/events");
        request.setAttribute(RequestDiagnosticAttributes.CORRELATION_ID, correlationId);
        request.setAttribute(RequestDiagnosticAttributes.SESSION_ID, sessionId);
        return request;
    }
}