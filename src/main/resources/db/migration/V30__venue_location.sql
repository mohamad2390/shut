-- A venue can be pinned on the map: where the owner says it is.
ALTER TABLE venues
    ADD COLUMN latitude  DOUBLE PRECISION,
    ADD COLUMN longitude DOUBLE PRECISION,
    ADD CONSTRAINT venues_location_pair CHECK ((latitude IS NULL) = (longitude IS NULL)),
    ADD CONSTRAINT venues_latitude_range CHECK (latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT venues_longitude_range CHECK (longitude BETWEEN -180 AND 180);
