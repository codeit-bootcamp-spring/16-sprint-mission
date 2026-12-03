-- 기존 테이블 삭제 (외래키 의존 순서의 역순)
DROP TABLE IF EXISTS message_attachments CASCADE;
DROP TABLE IF EXISTS messages CASCADE;
DROP TABLE IF EXISTS read_statuses CASCADE;
DROP TABLE IF EXISTS channels CASCADE;
DROP TABLE IF EXISTS user_statuses CASCADE;
DROP TABLE IF EXISTS users CASCADE;
DROP TABLE IF EXISTS binary_contents CASCADE;

-- binary_contents create
CREATE TABLE binary_contents
(
    id           uuid PRIMARY KEY,
    created_at   timestamptz  NOT NULL,
    file_name    varchar(255) NOT NULL,
    size         bigint       NOT NULL,
    content_type varchar(100) NOT NULL
);

-- users create
CREATE TABLE users
(
    id         uuid PRIMARY KEY,
    created_at timestamptz        NOT NULL,
    updated_at timestamptz,
    username   varchar(50) UNIQUE NOT NULL,
    email      varchar(100) UNIQUE NOT NULL,
    password   varchar(60)        NOT NULL,
    profile_id uuid REFERENCES binary_contents (id) ON DELETE SET NULL
);

-- user_statuses create
CREATE TABLE user_statuses
(
    id             uuid PRIMARY KEY,
    created_at     timestamptz NOT NULL,
    updated_at     timestamptz,
    user_id        uuid        NOT NULL UNIQUE REFERENCES users (id) ON DELETE CASCADE,
    last_active_at timestamptz NOT NULL
);

-- channels create
CREATE TABLE channels
(
    id          uuid PRIMARY KEY,
    created_at  timestamptz NOT NULL,
    updated_at  timestamptz,
    name        varchar(100),
    description varchar(500),
    type        varchar(10) NOT NULL CHECK (type IN ('PUBLIC', 'PRIVATE'))
);

-- read_statuses create
CREATE TABLE read_statuses
(
    id           uuid PRIMARY KEY,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz,
    user_id      uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    channel_id   uuid        NOT NULL REFERENCES channels (id) ON DELETE CASCADE,
    last_read_at timestamptz NOT NULL,
    UNIQUE (user_id, channel_id)
);

-- messages create
CREATE TABLE messages
(
    id         uuid PRIMARY KEY,
    created_at timestamptz NOT NULL,
    updated_at timestamptz,
    content    text,
    channel_id uuid        NOT NULL REFERENCES channels (id) ON DELETE CASCADE,
    author_id  uuid REFERENCES users (id) ON DELETE SET NULL
);

-- message_attachments create
CREATE TABLE message_attachments
(
    message_id    uuid NOT NULL REFERENCES messages (id) ON DELETE CASCADE,
    attachment_id uuid NOT NULL UNIQUE REFERENCES binary_contents (id) ON DELETE CASCADE,
    PRIMARY KEY (message_id, attachment_id)
);

-- 메시지 커서 기반 조회(channel_id 조건 + created_at 정렬)용 인덱스
CREATE INDEX idx_messages_channel_created_at ON messages (channel_id, created_at DESC);