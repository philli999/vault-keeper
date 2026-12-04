CREATE TABLE note (
                      path        TEXT PRIMARY KEY,
                      title       TEXT  NOT NULL,
                      category    TEXT,
                      frontmatter JSONB NOT NULL,
                      body        TEXT  NOT NULL
);

CREATE INDEX note_category_idx ON note (category);

CREATE TABLE note_tag (
                          note_path TEXT NOT NULL REFERENCES note (path) ON DELETE CASCADE,
                          tag       TEXT NOT NULL,
                          PRIMARY KEY (note_path, tag)
);

CREATE TABLE note_link (
                           id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                           source_path  TEXT NOT NULL REFERENCES note (path) ON DELETE CASCADE,
                           target       TEXT NOT NULL,
                           heading      TEXT,
                           display_text TEXT,
                           field        TEXT,
                           target_path  TEXT
);

CREATE INDEX note_link_source_path_idx ON note_link (source_path);
CREATE INDEX note_link_target_path_idx ON note_link (target_path);