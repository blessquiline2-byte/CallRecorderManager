package org.datavoice.recordingmanager.web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies each HTTP request receives a response-visible correlation identifier.
 *
 * @author Brandon N
 */
class RequestCorrelationFilterTest {

    /**
     * Verifies generated correlation context is attached to the request and response.
     *
     * @throws Exception if the servlet filter fails
     */
    @Test
    void assignsCorrelationIdToRequestAndResponse() throws Exception {
        RequestCorrelationFilter filter = new RequestCorrelationFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/events");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        String correlationId = (String) request.getAttribute(RequestDiagnosticAttributes.CORRELATION_ID);
        assertNotNull(correlationId);
        assertTrue(isUuid(correlationId));
        assertEquals(correlationId, response.getHeader(RequestCorrelationFilter.CORRELATION_HEADER));
    }

    private boolean isUuid(String value) {
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}