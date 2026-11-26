package org.datavoice.recordingmanager.exception;

/**
 * Signals that recording search criteria fail validation.
 *
 * @author Brandon N
 */
public class InvalidSearchException extends RuntimeException {

    /**
     * Creates a search-validation failure with the supplied detail message.
     *
     * @param message explanation of why the search criteria are invalid
     */
    public InvalidSearchException(String message) {
        super(message);
    }
}