CREATE TABLE IF NOT EXISTS binary_contents (
                                               id UUID PRIMARY KEY,
                                               created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                               file_name VARCHAR(255) NOT NULL,
    size BIGINT NOT NULL CHECK (size >= 0),
    content_type VARCHAR(100) NOT NULL
    );

CREATE TABLE IF NOT EXISTS users (
                                     id UUID PRIMARY KEY,
                                     created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                     updated_at TIMESTAMP WITH TIME ZONE,

                                     username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(60) NOT NULL,

    profile_id UUID,

    CONSTRAINT uk_users_profile_id
    UNIQUE (profile_id),

    CONSTRAINT fk_users_profile
    FOREIGN KEY (profile_id)
    REFERENCES binary_contents(id)
    ON DELETE SET NULL
    );

CREATE TABLE IF NOT EXISTS channels (
                                        id UUID PRIMARY KEY,
                                        created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                        updated_at TIMESTAMP WITH TIME ZONE,

                                        name VARCHAR(100),
    description VARCHAR(500),

    type VARCHAR(10) NOT NULL
    CHECK (type IN ('PUBLIC', 'PRIVATE'))
    );

CREATE TABLE IF NOT EXISTS user_statuses (
                                             id UUID PRIMARY KEY,
                                             created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                             updated_at TIMESTAMP WITH TIME ZONE,

                                             user_id UUID NOT NULL UNIQUE,
                                             last_active_at TIMESTAMP WITH TIME ZONE NOT NULL,

                                             CONSTRAINT fk_user_statuses_user
                                             FOREIGN KEY (user_id)
    REFERENCES users(id)
    ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS read_statuses (
                                             id UUID PRIMARY KEY,
                                             created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                             updated_at TIMESTAMP WITH TIME ZONE,

                                             user_id UUID NOT NULL,
                                             channel_id UUID NOT NULL,
                                             last_read_at TIMESTAMP WITH TIME ZONE NOT NULL,

                                             CONSTRAINT uk_read_status_user_channel
                                             UNIQUE (user_id, channel_id),

    CONSTRAINT fk_read_statuses_user
    FOREIGN KEY (user_id)
    REFERENCES users(id)
    ON DELETE CASCADE,

    CONSTRAINT fk_read_statuses_channel
    FOREIGN KEY (channel_id)
    REFERENCES channels(id)
    ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS messages (
                                        id UUID PRIMARY KEY,
                                        created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                        updated_at TIMESTAMP WITH TIME ZONE,

                                        content TEXT,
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

CREATE TABLE IF NOT EXISTS message_attachments (
                                                   message_id UUID NOT NULL,
                                                   attachment_id UUID NOT NULL UNIQUE,

                                                   CONSTRAINT pk_message_attachments
                                                   PRIMARY KEY (message_id, attachment_id),

    CONSTRAINT fk_message_attachments_message
    FOREIGN KEY (message_id)
    REFERENCES messages(id)
    ON DELETE CASCADE,

    CONSTRAINT fk_message_attachments_file
    FOREIGN KEY (attachment_id)
    REFERENCES binary_contents(id)
    ON DELETE CASCADE
    );

CREATE INDEX IF NOT EXISTS idx_messages_channel_created_at
    ON messages(channel_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_read_statuses_user
    ON read_statuses(user_id);

CREATE INDEX IF NOT EXISTS idx_messages_channel_created_id
    ON messages(channel_id, created_at DESC, id DESC);

-- 이미 생성된 users 테이블에도
-- 프로필 UNIQUE 제약 조건을 적용한다.
CREATE UNIQUE INDEX IF NOT EXISTS uk_users_profile_id
    ON users(profile_id);