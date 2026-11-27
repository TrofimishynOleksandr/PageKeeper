-- Users of the app
CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    display_name  VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL
);

-- Reading progress of a book (identified by the SHA-256 of its file) for one user
CREATE TABLE book_progress (
    id                UUID             PRIMARY KEY,
    user_id           UUID             NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    fingerprint       VARCHAR(64)      NOT NULL,
    title             VARCHAR(255)     NOT NULL,
    author            VARCHAR(255),
    format            VARCHAR(10)      NOT NULL CHECK (format IN ('TXT', 'EPUB')),
    position          INTEGER          NOT NULL CHECK (position >= 0),
    progress          DOUBLE PRECISION NOT NULL CHECK (progress BETWEEN 0 AND 1),
    updated_at        TIMESTAMPTZ      NOT NULL,
    deleted           BOOLEAN          NOT NULL DEFAULT FALSE,
    server_updated_at TIMESTAMPTZ      NOT NULL,
    CONSTRAINT uq_book_progress_user_book UNIQUE (user_id, fingerprint)
);
CREATE INDEX idx_book_progress_user_changes ON book_progress (user_id, server_updated_at);

-- Bookmarks; the id is generated on the phone
CREATE TABLE bookmarks (
    id                UUID         PRIMARY KEY,
    user_id           UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    book_fingerprint  VARCHAR(64)  NOT NULL,
    position          INTEGER      NOT NULL CHECK (position >= 0),
    snippet           VARCHAR(500),
    created_at        TIMESTAMPTZ  NOT NULL,
    updated_at        TIMESTAMPTZ  NOT NULL,
    deleted           BOOLEAN      NOT NULL DEFAULT FALSE,
    server_updated_at TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_bookmarks_user_changes ON bookmarks (user_id, server_updated_at);

-- Reading sessions for statistics (append-only)
CREATE TABLE reading_sessions (
    id               UUID        PRIMARY KEY,
    user_id          UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    book_fingerprint VARCHAR(64) NOT NULL,
    started_at       TIMESTAMPTZ NOT NULL,
    duration_seconds INTEGER     NOT NULL CHECK (duration_seconds > 0),
    pages_read       INTEGER     NOT NULL CHECK (pages_read >= 0),
    received_at      TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_reading_sessions_user_started ON reading_sessions (user_id, started_at);
