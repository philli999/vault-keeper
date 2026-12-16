CREATE TABLE combat_state
(
    id         SMALLINT PRIMARY KEY CHECK (id = 1),
    state      JSONB       NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);