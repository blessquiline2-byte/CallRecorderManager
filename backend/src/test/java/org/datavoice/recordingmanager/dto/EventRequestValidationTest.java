package org.datavoice.recordingmanager.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies request validation for event location coordinates.
 *
 * @author Brandon N
 */
class EventRequestValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    /**
     * Initializes the Jakarta Bean Validation provider for the tests.
     */
    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    /**
     * Releases the validation provider after the test class completes.
     */
    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    /**
     * Verifies that invalid latitude and longitude values are rejected.
     */
    @Test
    void rejectsCoordinatesOutsideGeographicRanges() {
        EventRequest request = eventRequest(90.01, -180.01);

        Set<String> invalidProperties = validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertEquals(Set.of("location.lat", "location.lon"), invalidProperties);
    }

    /**
     * Verifies that a supplied location must include both coordinates.
     */
    @Test
    void rejectsMissingCoordinates() {
        EventRequest request = eventRequest(null, null);

        Set<String> invalidProperties = validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertEquals(Set.of("location.lat", "location.lon"), invalidProperties);
    }

    private EventRequest eventRequest(Double latitude, Double longitude) {
        return EventRequest.builder()
                .type("START")
                .sessionId("sess-123")
                .agentId("a-42")
                .caller("+12025550123")
                .callee("+12025559876")
                .timestamp(Instant.parse("2026-11-13T08:21:32Z"))
                .location(EventRequest.LocationRequest.builder().lat(latitude).lon(longitude).build())
                .build();
    }
}