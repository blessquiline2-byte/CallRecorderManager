package org.datavoice.recordingmanager.exception;

/**
 * Signals that the current user is not authorized to access a resource.
 *
 * @author Brandon N
 */
public class AccessDeniedException extends RuntimeException {

    /**
     * Creates an authorization failure with the supplied detail message.
     *
     * @param message explanation of the denied access
     */
    public AccessDeniedException(String message) {
        super(message);
    }
}
