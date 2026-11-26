package org.datavoice.recordingmanager.exception;

/**
 * Signals that an ingested recording event is invalid or inconsistent.
 *
 * @author Brandon N
 */
public class InvalidEventException extends RuntimeException {

    /**
     * Creates an invalid-event failure with the supplied detail message.
     *
     * @param message explanation of why the event is invalid
     */
    public InvalidEventException(String message) {
        super(message);
    }
}
