-- binary_contents create
CREATE TABLE binary_contents (
                                 id uuid PRIMARY KEY,
                                 created_at timestamptz NOT NULL,
                                 file_name varchar(255) NOT NULL,
                                 size bigint NOT NULL,
                                 content_type varchar(100) NOT NULL,
                                 bytes bytea NOT NULL
);

-- users create
CREATE TABLE users (
                       id uuid PRIMARY KEY,
                       created_at timestamptz NOT NULL,
                       updated_at timestamptz,
                       username varchar(50) UNIQUE NOT NULL,
                       email varchar(100) UNIQUE NOT NULL,
                       password varchar(60) NOT NULL,
                       profile_id uuid REFERENCES binary_contents (id) ON DELETE SET NULL
);

-- user_statuses create
CREATE TABLE user_statuses (
                               id uuid PRIMARY KEY,
                               created_at timestamptz NOT NULL,
                               updated_at timestamptz,
                               user_id uuid REFERENCES users (id) ON DELETE CASCADE NOT NULL,
                               last_active_at timestamptz NOT NULL
);

-- channels create
CREATE TABLE channels (
                          id uuid PRIMARY KEY,
                          created_at timestamptz NOT NULL,
                          updated_at timestamptz,
                          name varchar(100),
                          description varchar(500),
                          type varchar(10) CHECK (type IN ('PUBLIC', 'PRIVATE')) NOT NULL
);

-- read_statuses create
CREATE TABLE read_statuses (
                               id uuid PRIMARY KEY,
                               created_at timestamptz NOT NULL,
                               updated_at timestamptz,
                               user_id uuid REFERENCES users (id) ON DELETE CASCADE UNIQUE NOT NULL,
                               channel_id uuid REFERENCES channels (id) ON DELETE CASCADE UNIQUE NOT NULL,
                               last_read_at timestamptz NOT NULL
);

-- message create
CREATE TABLE messages (
                          id uuid PRIMARY KEY,
                          created_at timestamptz NOT NULL,
                          updated_at timestamptz,
                          content text,
                          channel_id uuid REFERENCES channels (id) ON DELETE CASCADE NOT NULL,
                          author_id uuid REFERENCES users (id) ON DELETE SET NULL
);

-- message_attchaments create
CREATE TABLE message_attachments (
                                     message_id uuid REFERENCES messages (id) ON DELETE CASCADE,
                                     attachment_id uuid REFERENCES binary_contents (id) ON DELETE CASCADE
);