-- V1: Initial schema for DataVoice Recording Manager

-- Users table
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    agent_id VARCHAR(255)
);

-- Recordings table
CREATE TABLE recordings (
    id BIGSERIAL PRIMARY KEY,
    session_id VARCHAR(255) NOT NULL UNIQUE,
    agent_id VARCHAR(255) NOT NULL,
    caller VARCHAR(255) NOT NULL,
    callee VARCHAR(255) NOT NULL,
    start_time TIMESTAMP WITH TIME ZONE,
    end_time TIMESTAMP WITH TIME ZONE,
    duration BIGINT,
    status VARCHAR(50) NOT NULL,
    media_path TEXT,
    transcription TEXT,
    summary TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Indexes on recordings
CREATE INDEX idx_recordings_agent_id ON recordings(agent_id);
CREATE INDEX idx_recordings_start_time ON recordings(start_time);
CREATE INDEX idx_recordings_end_time ON recordings(end_time);
CREATE INDEX idx_recordings_caller ON recordings(caller);
CREATE INDEX idx_recordings_callee ON recordings(callee);

-- Recording locations table
CREATE TABLE recording_locations (
    id BIGSERIAL PRIMARY KEY,
    recording_id BIGINT NOT NULL REFERENCES recordings(id) ON DELETE CASCADE,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    event_timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    event_type VARCHAR(10) NOT NULL
);

CREATE INDEX idx_recording_locations_recording_id ON recording_locations(recording_id);

-- Tags table
CREATE TABLE tags (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    name_lower VARCHAR(255) NOT NULL
);

CREATE INDEX idx_tags_name_lower ON tags(name_lower);

-- Recording tags join table
CREATE TABLE recording_tags (
    tag_id BIGINT NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
    recording_id BIGINT NOT NULL REFERENCES recordings(id) ON DELETE CASCADE,
    PRIMARY KEY (tag_id, recording_id)
);
