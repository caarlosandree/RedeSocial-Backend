-- ============================================================================
-- V6: Align serialized_event with Spring Modulith JpaEventPublication
-- ============================================================================
-- JpaEventPublication.serializedEvent is String → Hibernate validates VARCHAR,
-- not BYTEA. V3 incorrectly used BYTEA.
-- Existing UTF-8 byte payloads become text via convert_from; empty bytea becomes ''.
-- ============================================================================

ALTER TABLE event_publication
    ALTER COLUMN serialized_event TYPE VARCHAR(255)
        USING convert_from(serialized_event, 'UTF8');

ANALYZE event_publication;
