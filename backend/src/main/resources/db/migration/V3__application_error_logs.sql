CREATE TABLE application_error_logs (
    id BIGSERIAL PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL,
    exception_type VARCHAR(255) NOT NULL,
    exception_message VARCHAR(1000),
    request_method VARCHAR(16),
    request_path VARCHAR(512),
    correlation_id VARCHAR(36),
    session_id VARCHAR(255)
);

CREATE INDEX idx_application_error_logs_session_time
    ON application_error_logs (session_id, occurred_at DESC);

CREATE INDEX idx_application_error_logs_correlation_id
    ON application_error_logs (correlation_id);