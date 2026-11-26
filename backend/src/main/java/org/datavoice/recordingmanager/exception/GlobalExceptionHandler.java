package org.datavoice.recordingmanager.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.datavoice.recordingmanager.dto.ErrorResponse;
import org.datavoice.recordingmanager.service.UnexpectedErrorLogger;
import org.datavoice.recordingmanager.web.RequestDiagnosticAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.Instant;
import java.util.stream.Collectors;

/**
 * Translates application exceptions into consistent HTTP error responses.
 *
 * @author Brandon N
 */
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final UnexpectedErrorLogger errorLoggingService;

    /**
     * Maps a missing-resource exception to an HTTP 404 response.
     *
     * @param ex exception describing the missing resource
     * @return the not-found error response
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex) {
        ErrorResponse error = ErrorResponse.builder()
                .error("Not Found")
                .message(ex.getMessage())
                .timestamp(Instant.now())
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    /**
     * Maps an authorization failure to an HTTP 403 response.
     *
     * @param ex exception describing the denied access
     * @return the forbidden error response
     */
    @ExceptionHandler({
            org.springframework.security.access.AccessDeniedException.class,
            org.datavoice.recordingmanager.exception.AccessDeniedException.class
    })
    public ResponseEntity<ErrorResponse> handleAccessDenied(RuntimeException ex) {
        ErrorResponse error = ErrorResponse.builder()
                .error("Access Denied")
                .message("You do not have permission to access this resource")
                .timestamp(Instant.now())
                .build();
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    /**
     * Maps a resource conflict to an HTTP 409 response.
     *
     * @param ex exception describing the duplicate resource
     * @return the conflict error response
     */
    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateResource(DuplicateResourceException ex) {
        ErrorResponse error = ErrorResponse.builder()
                .error("Conflict")
                .message(ex.getMessage())
                .timestamp(Instant.now())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    /**
     * Maps an invalid event to an HTTP 400 response.
     *
     * @param ex exception describing why the event is invalid
     * @return the bad-request error response
     */
    @ExceptionHandler(InvalidEventException.class)
    public ResponseEntity<ErrorResponse> handleInvalidEvent(InvalidEventException ex) {
        ErrorResponse error = ErrorResponse.builder()
                .error("Bad Request")
                .message(ex.getMessage())
                .timestamp(Instant.now())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /**
     * Maps invalid search criteria to an HTTP 400 response.
     *
     * @param ex exception describing why the search is invalid
     * @return the bad-request error response
     */
    @ExceptionHandler(InvalidSearchException.class)
    public ResponseEntity<ErrorResponse> handleInvalidSearch(InvalidSearchException ex) {
        ErrorResponse error = ErrorResponse.builder()
                .error("Bad Request")
                .message(ex.getMessage())
                .timestamp(Instant.now())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /**
     * Maps a media upload failure to an HTTP 400 response.
     *
     * @param ex exception describing the media failure
     * @return the bad-request error response
     */
    @ExceptionHandler(MediaUploadException.class)
    public ResponseEntity<ErrorResponse> handleMediaUpload(MediaUploadException ex) {
        ErrorResponse error = ErrorResponse.builder()
                .error("Bad Request")
                .message(ex.getMessage())
                .timestamp(Instant.now())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /**
     * Maps invalid credentials to an HTTP 401 response without disclosing account details.
     *
     * @param ex exception describing the authentication failure
     * @return the unauthorized error response
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        ErrorResponse error = ErrorResponse.builder()
                .error("Unauthorized")
                .message("Invalid username or password")
                .timestamp(Instant.now())
                .build();
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    /**
     * Maps bean validation failures to an HTTP 400 response containing field messages.
     *
     * @param ex exception containing the validation results
     * @return the validation error response
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        String messages = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));

        ErrorResponse error = ErrorResponse.builder()
                .error("Validation Error")
                .message(messages)
                .timestamp(Instant.now())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /**
     * Maps an unreadable request body to an HTTP 400 response.
     *
     * @param ex exception describing the request parsing failure
     * @return the bad-request error response
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMalformedRequest(HttpMessageNotReadableException ex) {
        ErrorResponse error = ErrorResponse.builder()
                .error("Bad Request")
                .message("Request body contains malformed or invalid values")
                .timestamp(Instant.now())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /**
     * Maps an oversized upload to an HTTP 413 response.
     *
     * @param ex exception describing the upload size failure
     * @return the payload-too-large error response
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        ErrorResponse error = ErrorResponse.builder()
                .error("Payload Too Large")
                .message("File size exceeds the maximum allowed size")
                .timestamp(Instant.now())
                .build();
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(error);
    }

    /**
     * Logs an unhandled exception and returns a generic HTTP 500 response.
     *
     * @param ex unexpected exception to log
     * @param request HTTP request providing correlation and route context
     * @return the internal-server-error response
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex, HttpServletRequest request) {
        String correlationId = (String) request.getAttribute(RequestDiagnosticAttributes.CORRELATION_ID);
        String sessionId = (String) request.getAttribute(RequestDiagnosticAttributes.SESSION_ID);
        String requestMethod = request.getMethod();
        String requestPath = request.getRequestURI();
        try {
            errorLoggingService.logUnexpectedError(ex, correlationId, sessionId, requestMethod, requestPath);
        } catch (RuntimeException loggingFailure) {
            log.error("Could not persist error diagnostics for correlationId={} sessionId={}",
                    correlationId, sessionId, loggingFailure);
        }
        log.error("Unexpected API failure correlationId={} sessionId={} method={} path={}",
                correlationId, sessionId, requestMethod, requestPath, ex);
        ErrorResponse error = ErrorResponse.builder()
                .error("Internal Server Error")
                .message("An unexpected error occurred")
                .timestamp(Instant.now())
                .build();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
