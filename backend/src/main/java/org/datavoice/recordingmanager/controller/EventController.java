package org.datavoice.recordingmanager.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.datavoice.recordingmanager.dto.EventRequest;
import org.datavoice.recordingmanager.service.EventService;
import org.datavoice.recordingmanager.web.RequestDiagnosticAttributes;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Receives telephony recording lifecycle events through the REST API.
 *
 * @author Brandon N
 */
@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    /**
     * Processes a recording lifecycle event and responds with a created status.
     *
     * @param request validated event data
     * @param servletRequest HTTP request used to attach diagnostic session context
     * @return an empty response with HTTP status 201
     */
    @PostMapping
    public ResponseEntity<Void> processEvent(@Valid @RequestBody EventRequest request, HttpServletRequest servletRequest) {
        servletRequest.setAttribute(RequestDiagnosticAttributes.SESSION_ID, request.getSessionId());
        eventService.processEvent(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
