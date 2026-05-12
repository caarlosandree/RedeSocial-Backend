-- ============================================================================
-- V4: Add missing columns to event_publication table
-- ============================================================================
-- Add columns that were missing from V3 to match Spring Modulith 2.0.6 schema
-- ============================================================================

-- Add missing columns
ALTER TABLE event_publication 
    ADD COLUMN IF NOT EXISTS completion_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS last_attempt TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS last_exception TEXT;

-- Make payload nullable (it was NOT NULL in V3)
ALTER TABLE event_publication 
    ALTER COLUMN payload DROP NOT NULL;

-- Add index for completion attempts
CREATE INDEX IF NOT EXISTS idx_event_publication_completion_attempts ON event_publication(completion_attempts);

ANALYZE event_publication;
