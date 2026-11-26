package org.datavoice.recordingmanager.exception;

/**
 * Signals that a requested resource conflicts with an existing resource.
 *
 * @author Brandon N
 */
public class DuplicateResourceException extends RuntimeException {

    /**
     * Creates a conflict failure with the supplied detail message.
     *
     * @param message explanation of the resource conflict
     */
    public DuplicateResourceException(String message) {
        super(message);
    }
}
