package org.datavoice.recordingmanager.exception;

/**
 * Signals that the requested recording or related resource does not exist.
 *
 * @author Brandon N
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * Creates a not-found failure with the supplied detail message.
     *
     * @param message explanation of the missing resource
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
