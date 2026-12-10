-- CREATED_AT held the app's local time with no zone, so a client could not tell which instant it
-- was. Store an instant instead. Existing values are read as UTC, the zone the Docker image runs in.
ALTER TABLE SPECIFICATION
    ALTER COLUMN CREATED_AT TYPE TIMESTAMPTZ USING CREATED_AT AT TIME ZONE 'UTC';
