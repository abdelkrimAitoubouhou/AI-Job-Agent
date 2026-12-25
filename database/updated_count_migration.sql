-- Add the count of refreshed offers to collection history.
-- Existing rows are initialized to zero.
ALTER TABLE job_fetch_history
    ADD COLUMN IF NOT EXISTS updated_count INTEGER NOT NULL DEFAULT 0;
