DROP TABLE IF EXISTS binary_contents CASCADE;
DROP TABLE IF EXISTS user_statuses CASCADE;
DROP TABLE IF EXISTS users CASCADE;
DROP TABLE IF EXISTS channels CASCADE;
DROP TABLE IF EXISTS read_statuses CASCADE;
DROP TABLE IF EXISTS messages CASCADE;
DROP TABLE IF EXISTS message_attachments CASCADE;
DROP TYPE IF EXISTS channel_type;

CREATE TABLE binary_contents
(
    id           uuid PRIMARY KEY,
    created_at   timestamptz  NOT NULL,
    file_name    VARCHAR(255) NOT NULL,
    size         BIGINT       NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    bytes        bytea        NOT NULL
);

CREATE TABLE users
(
    id         uuid PRIMARY KEY,
    created_at timestamptz         NOT NULL,
    updated_at timestamptz,
    username   VARCHAR(50) UNIQUE  NOT NULL,
    email      VARCHAR(100) UNIQUE NOT NULL,
    password   VARCHAR(60)         NOT NULL,
    profile_id uuid
        CONSTRAINT fk_users_binary_contents REFERENCES binary_contents (id) ON DELETE SET NULL
);

CREATE TABLE user_statuses
(
    id             uuid PRIMARY KEY,
    created_at     timestamptz NOT NULL,
    updated_at     timestamptz,
    user_id        uuid UNIQUE NOT NULL
        CONSTRAINT fk_user_statuses_users REFERENCES users (id) ON DELETE CASCADE,
    last_active_at timestamptz NOT NULL
);

CREATE TYPE channel_type AS ENUM ('PUBLIC', 'PRIVATE');

CREATE TABLE channels
(
    id          uuid PRIMARY KEY,
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz,
    name        VARCHAR(100),
    description VARCHAR(500),
    type        channel_type NOT NULL
);

CREATE TABLE read_statuses
(
    id           uuid PRIMARY KEY,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz,
    user_id      uuid        NOT NULL
        CONSTRAINT fk_read_statuses_users REFERENCES users (id) ON DELETE CASCADE,
    channel_id   uuid        NOT NULL
        CONSTRAINT fk_read_statuses_channels REFERENCES channels (id) ON DELETE CASCADE,
    last_read_at timestamptz NOT NULL,

    CONSTRAINT uk_user_id_channel_id UNIQUE (user_id, channel_id)
);

CREATE TABLE messages
(
    id         uuid PRIMARY KEY,
    created_at timestamptz NOT NULL,
    updated_at timestamptz,
    content    text,
    channel_id uuid        NOT NULL
        CONSTRAINT fk_messages_channels REFERENCES channels (id) ON DELETE CASCADE,
    author_id  uuid
        CONSTRAINT fk_messages_users REFERENCES users (id) ON DELETE SET NULL
);

CREATE TABLE message_attachments
(
    message_id    uuid NOT NULL
        CONSTRAINT fk_message_attachments_messages REFERENCES messages (id) ON DELETE CASCADE,
    attachment_id uuid NOT NULL
        CONSTRAINT fk_message_attachments_binary_contents REFERENCES binary_contents (id) ON DELETE CASCADE
);