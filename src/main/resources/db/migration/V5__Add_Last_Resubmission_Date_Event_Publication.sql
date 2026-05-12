-- ============================================================================
-- V5: Add last_resubmission_date to event_publication
-- ============================================================================
-- Matches org.springframework.modulith.events.jpa.JpaEventPublication
-- (DefaultJpaEventPublication): lastResubmissionDate is Instant -> TIMESTAMPTZ.
-- ============================================================================

ALTER TABLE event_publication
    ADD COLUMN IF NOT EXISTS last_resubmission_date TIMESTAMPTZ;

ANALYZE event_publication;
