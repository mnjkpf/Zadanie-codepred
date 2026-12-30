-- Lets a GiST index compare plain text values with "="
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- Guards against overlapping reservations created by concurrent requests
ALTER TABLE reservations
    ADD CONSTRAINT no_overlapping_reservations
    EXCLUDE USING gist (
        lower(room_name) WITH =,
        tsrange(start_time, end_time) WITH &&
    ) WHERE (status = 'ACTIVE');
