-- =============================================
-- 1. ENUM TYPE
-- =============================================

-- 채널 타입: PUBLIC(공개), PRIVATE(비공개)
DO $$
BEGIN
CREATE TYPE channel_type AS ENUM ('PUBLIC', 'PRIVATE');
EXCEPTION
    WHEN duplicate_object THEN NULL;
END $$;


-- =============================================
-- 2. BINARY_CONTENTS
-- =============================================

CREATE TABLE binary_contents (
                                 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 created_at TIMESTAMPTZ NOT NULL,
                                 file_name VARCHAR(255) NOT NULL,
                                 size BIGINT NOT NULL,
                                 content_type VARCHAR(100) NOT NULL,
                                 bytes BYTEA NOT NULL
);


-- =============================================
-- 3. USERS
-- =============================================

CREATE TABLE users (
                       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       created_at TIMESTAMPTZ NOT NULL,
                       updated_at TIMESTAMPTZ,
                       username VARCHAR(50) NOT NULL UNIQUE,
                       email VARCHAR(100) NOT NULL UNIQUE,
                       password VARCHAR(60) NOT NULL,
                       profile_id UUID UNIQUE,

                       CONSTRAINT fk_users_profile
                           FOREIGN KEY (profile_id)
                               REFERENCES binary_contents(id)
                               ON DELETE SET NULL
);


-- =============================================
-- 4. CHANNELS
-- =============================================

CREATE TABLE channels (
                          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                          created_at TIMESTAMPTZ NOT NULL,
                          updated_at TIMESTAMPTZ,
                          name VARCHAR(100),
                          description VARCHAR(500),
                          type VARCHAR(10) NOT NULL,

                          CONSTRAINT ck_channels_type
                              CHECK (type IN ('PUBLIC', 'PRIVATE'))
);


-- =============================================
-- 5. USER_STATUSES
-- =============================================

CREATE TABLE user_statuses (
                               id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                               created_at TIMESTAMPTZ NOT NULL,
                               updated_at TIMESTAMPTZ,
                               user_id UUID NOT NULL UNIQUE,
                               last_active_at TIMESTAMPTZ NOT NULL,

                               CONSTRAINT fk_user_statuses_user
                                   FOREIGN KEY (user_id)
                                       REFERENCES users(id)
                                       ON DELETE CASCADE
);


-- =============================================
-- 6. READ_STATUSES
-- =============================================

CREATE TABLE read_statuses (
                               id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                               created_at TIMESTAMPTZ NOT NULL,
                               updated_at TIMESTAMPTZ,
                               user_id UUID NOT NULL,
                               channel_id UUID NOT NULL,
                               last_read_at TIMESTAMPTZ NOT NULL,

                               CONSTRAINT uk_read_statuses_user_channel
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


-- =============================================
-- 7. MESSAGES
-- =============================================

CREATE TABLE messages (
                          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                          created_at TIMESTAMPTZ NOT NULL,
                          updated_at TIMESTAMPTZ,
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


-- =============================================
-- 8. MESSAGE_ATTACHMENTS
-- =============================================

CREATE TABLE message_attachments (
                                     message_id UUID NOT NULL,
                                     attachment_id UUID NOT NULL,

                                     CONSTRAINT pk_message_attachments
                                         PRIMARY KEY (message_id, attachment_id),

                                     CONSTRAINT uk_message_attachments_attachment
                                         UNIQUE (attachment_id),

                                     CONSTRAINT fk_message_attachments_message
                                         FOREIGN KEY (message_id)
                                             REFERENCES messages(id)
                                             ON DELETE CASCADE,

                                     CONSTRAINT fk_message_attachments_binary_content
                                         FOREIGN KEY (attachment_id)
                                             REFERENCES binary_contents(id)
                                             ON DELETE CASCADE
);