package org.datavoice.recordingmanager.web;

/**
 * Defines servlet request attributes used to correlate error diagnostics.
 *
 * @author Brandon N
 */
public final class RequestDiagnosticAttributes {

    public static final String CORRELATION_ID = RequestDiagnosticAttributes.class.getName() + ".correlationId";
    public static final String SESSION_ID = RequestDiagnosticAttributes.class.getName() + ".sessionId";

    private RequestDiagnosticAttributes() {
    }
}