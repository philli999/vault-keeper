ALTER TABLE note ADD COLUMN search TSVECTOR
    GENERATED ALWAYS AS (
        setweight(to_tsvector('german', title), 'A') ||
        setweight(to_tsvector('german', body), 'B')
        ) STORED;

CREATE INDEX note_search_idx ON note USING GIN (search);