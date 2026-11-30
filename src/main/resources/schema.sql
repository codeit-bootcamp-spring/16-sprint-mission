-- ==========================================
-- 1. binary_contents (첨부파일)
-- ==========================================
CREATE TABLE IF NOT EXISTS binary_contents (
                                               id UUID PRIMARY KEY,
                                               created_at TIMESTAMPTZ NOT NULL,
                                               file_name VARCHAR(255) NOT NULL,
    size BIGINT NOT NULL,
    content_type VARCHAR(100) NOT NULL
    );

-- ==========================================
-- 2. users (사용자)
-- ==========================================
CREATE TABLE IF NOT EXISTS users (
                                     id UUID PRIMARY KEY,
                                     created_at TIMESTAMPTZ NOT NULL,
                                     updated_at TIMESTAMPTZ NOT NULL,
                                     username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    profile_id UUID UNIQUE,

    CONSTRAINT fk_users_profile
    FOREIGN KEY (profile_id)
    REFERENCES binary_contents(id)
    ON DELETE SET NULL
    );

-- ==========================================
-- 3. user_statuses (사용자 접속 상태)
-- ==========================================
CREATE TABLE IF NOT EXISTS user_statuses (
                                             id UUID PRIMARY KEY,
                                             created_at TIMESTAMPTZ NOT NULL,
                                             updated_at TIMESTAMPTZ NOT NULL,
                                             user_id UUID NOT NULL UNIQUE,
                                             last_active_at TIMESTAMPTZ NOT NULL,

                                             CONSTRAINT fk_user_statuses_user
                                             FOREIGN KEY (user_id)
    REFERENCES users(id)
    ON DELETE CASCADE
    );

-- ==========================================
-- 4. channels (채널)
-- ==========================================
CREATE TABLE IF NOT EXISTS channels (
                                        id UUID PRIMARY KEY,
                                        created_at TIMESTAMPTZ NOT NULL,
                                        updated_at TIMESTAMPTZ NOT NULL,
                                        name VARCHAR(100),
    description VARCHAR(500),
    type VARCHAR(10) NOT NULL,

    CONSTRAINT chk_channels_type
    CHECK (type IN ('PUBLIC', 'PRIVATE'))
    );

-- ==========================================
-- 5. read_statuses (읽음 상태)
-- ==========================================
CREATE TABLE IF NOT EXISTS read_statuses (
                                             id UUID PRIMARY KEY,
                                             created_at TIMESTAMPTZ NOT NULL,
                                             updated_at TIMESTAMPTZ NOT NULL,
                                             user_id UUID NOT NULL,
                                             channel_id UUID NOT NULL,
                                             last_read_at TIMESTAMPTZ NOT NULL,

                                             CONSTRAINT fk_read_statuses_user
                                             FOREIGN KEY (user_id)
    REFERENCES users(id)
    ON DELETE CASCADE,

    CONSTRAINT fk_read_statuses_channel
    FOREIGN KEY (channel_id)
    REFERENCES channels(id)
    ON DELETE CASCADE,

    CONSTRAINT uk_read_statuses_user_channel
    UNIQUE (user_id, channel_id)
    );

-- ==========================================
-- 6. messages (메시지)
-- ==========================================
CREATE TABLE IF NOT EXISTS messages (
                                        id UUID PRIMARY KEY,
                                        created_at TIMESTAMPTZ NOT NULL,
                                        updated_at TIMESTAMPTZ NOT NULL,
                                        content TEXT NOT NULL,
                                        channel_id UUID NOT NULL,
                                        author_id UUID,

                                        CONSTRAINT fk_messages_channel
                                        FOREIGN KEY (channel_id)
    REFERENCES channels(id)
    ON DELETE CASCADE,

    CONSTRAINT fk_messages_author
    FOREIGN KEY (author_id)
    REFERENCES users(id)
    ON DELETE SET NULL
    );

-- ==========================================
-- 7. message_attachments (메시지 첨부파일)
-- ==========================================
CREATE TABLE IF NOT EXISTS message_attachments (
                                                   message_id UUID NOT NULL,
                                                   attachment_id UUID NOT NULL,

                                                   PRIMARY KEY (message_id, attachment_id),

    CONSTRAINT fk_message_attachments_message
    FOREIGN KEY (message_id)
    REFERENCES messages(id)
    ON DELETE CASCADE,

    CONSTRAINT fk_message_attachments_binary_content
    FOREIGN KEY (attachment_id)
    REFERENCES binary_contents(id)
    ON DELETE CASCADE
    );