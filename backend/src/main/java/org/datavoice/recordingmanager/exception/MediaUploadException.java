package org.datavoice.recordingmanager.exception;

/**
 * Signals an invalid or unsuccessful recording media operation.
 *
 * @author Brandon N
 */
public class MediaUploadException extends RuntimeException {

    /**
     * Creates a media-processing failure with the supplied detail message.
     *
     * @param message explanation of the media failure
     */
    public MediaUploadException(String message) {
        super(message);
    }

    /**
     * Creates a media-processing failure with its underlying cause.
     *
     * @param message explanation of the media failure
     * @param cause underlying I/O or processing failure
     */
    public MediaUploadException(String message, Throwable cause) {
        super(message, cause);
    }
}
