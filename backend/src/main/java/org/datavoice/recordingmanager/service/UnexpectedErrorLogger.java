package org.datavoice.recordingmanager.service;

/**
 * Defines the persistence boundary for unexpected server-side failures.
 *
 * @author Brandon N
 */
public interface UnexpectedErrorLogger {

    /**
     * Persists diagnostic details for an unexpected API failure.
     *
     * @param exception unexpected application failure
     * @param correlationId identifier assigned to the HTTP request
     * @param sessionId telephony recording session identifier, when available
     * @param requestMethod HTTP method that failed
     * @param requestPath request path without query parameters
     */
    void logUnexpectedError(Exception exception, String correlationId, String sessionId,
                            String requestMethod, String requestPath);
}