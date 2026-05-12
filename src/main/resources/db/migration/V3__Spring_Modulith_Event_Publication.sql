-- ============================================================================
-- V3: Spring Modulith Event Publication Table
-- ============================================================================
-- This table is required by Spring Modulith for event-based inter-module communication
-- It stores serialized events for reliable delivery between modules
-- Schema based on Spring Modulith 2.0.6 EventPublication entity
-- ============================================================================

CREATE TABLE IF NOT EXISTS event_publication (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    event_id UUID NOT NULL UNIQUE,
    event_type VARCHAR(255) NOT NULL,
    event_class VARCHAR(255) NOT NULL,
    payload BYTEA,
    serialized_event BYTEA NOT NULL,
    listener_id VARCHAR(255),
    publication_date TIMESTAMPTZ NOT NULL,
    completion_date TIMESTAMPTZ,
    status VARCHAR(50) NOT NULL,
    completion_attempts INTEGER NOT NULL DEFAULT 0,
    last_attempt TIMESTAMPTZ,
    last_exception TEXT
);

-- Index for event_id lookups
CREATE INDEX IF NOT EXISTS idx_event_publication_event_id ON event_publication(event_id);
-- Index for status queries
CREATE INDEX IF NOT EXISTS idx_event_publication_status ON event_publication(status);
-- Index for publication date (for cleanup of old events)
CREATE INDEX IF NOT EXISTS idx_event_publication_publication_date ON event_publication(publication_date);
-- Index for listener_id
CREATE INDEX IF NOT EXISTS idx_event_publication_listener_id ON event_publication(listener_id);
-- Index for completion attempts
CREATE INDEX IF NOT EXISTS idx_event_publication_completion_attempts ON event_publication(completion_attempts);

ANALYZE event_publication;
