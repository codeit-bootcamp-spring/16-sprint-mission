CREATE TABLE binary_contents (
         id           uuid PRIMARY KEY,        -- PK. 파일 ID
         created_at   timestamptz NOT NULL,     -- NN. 파일 등록 시각
         file_name    varchar(255) NOT NULL,   -- NN. 원본 파일명
         size         bigint NOT NULL,         -- NN. 파일 크기(바이트)
         content_type varchar(100) NOT NULL    -- NN. MIME 타입
);

CREATE TABLE users (
       id         uuid PRIMARY KEY,          -- PK. 사용자 ID
       created_at timestamptz NOT NULL,      -- NN. 가입 시각
       updated_at timestamptz,               -- 수정 시각. NULL 허용
       username   varchar(50) NOT NULL UNIQUE,  -- NN, UK. 중복 가입 이름 금지
       email      varchar(100) NOT NULL UNIQUE, -- NN, UK. 중복 이메일 금지
       password   varchar(255) NOT NULL,      -- NN. 비밀번호 해시 저장 필드
       profile_id uuid UNIQUE                -- UK. 하나의 프로필 파일을 여러 사용자가 참조할 수 없음
           REFERENCES binary_contents (id)   -- FK. 프로필 파일 참조
                                  ON DELETE SET NULL                -- 파일 삭제 시 사용자는 남기고 profile_id만 NULL
);

CREATE TABLE channels (
      id          uuid PRIMARY KEY,         -- PK. 채널 ID
      created_at  timestamptz NOT NULL,     -- NN. 채널 생성 시각
      updated_at  timestamptz,             -- 수정 시각. NULL 허용
      name        varchar(100),             -- 채널 이름. NULL 허용
      description varchar(500),             -- 채널 설명. NULL 허용
      type        varchar(10) NOT NULL       -- NN. 채널 유형
          CHECK (type IN ('PUBLIC', 'PRIVATE')) -- PUBLIC과 PRIVATE만 허용
);

CREATE TABLE user_statuses (
       id             uuid PRIMARY KEY,      -- PK. 사용자 상태 ID
       created_at     timestamptz NOT NULL,  -- NN. 상태 생성 시각
       updated_at     timestamptz,           -- 상태 수정 시각. NULL 허용
       user_id        uuid NOT NULL UNIQUE   -- NN, UK. 사용자당 상태는 최대 한 건
           REFERENCES users (id)             -- FK. 사용자 참조
               ON DELETE CASCADE,                -- 사용자 삭제 시 해당 상태도 삭제
       last_active_at timestamptz NOT NULL   -- NN. 마지막 접속 시각
);

CREATE TABLE read_statuses (
       id           uuid PRIMARY KEY,        -- PK. 읽음 상태 ID
       created_at   timestamptz NOT NULL,    -- NN. 읽음 상태 생성 시각
       updated_at   timestamptz,             -- 수정 시각. NULL 허용
       user_id      uuid NOT NULL            -- NN. 읽음 상태의 사용자 ID
           REFERENCES users (id)             -- FK. 사용자 참조
               ON DELETE CASCADE,                -- 사용자 삭제 시 해당 읽음 상태도 삭제
       channel_id   uuid NOT NULL            -- NN. 읽음 상태의 채널 ID
           REFERENCES channels (id)          -- FK. 채널 참조
               ON DELETE CASCADE,                -- 채널 삭제 시 해당 읽음 상태도 삭제
       last_read_at timestamptz NOT NULL,    -- NN. 사용자가 마지막으로 읽은 시각
       UNIQUE (user_id, channel_id)          -- 복합 UK. 같은 사용자의 같은 채널에 한 건만 허용
);

CREATE TABLE messages (
      id         uuid PRIMARY KEY,          -- PK. 메시지 ID
      created_at timestamptz NOT NULL,      -- NN. 메시지 작성 시각
      updated_at timestamptz,               -- 수정 시각. NULL 허용
      content    text,                      -- 메시지 본문. NULL 허용
      channel_id uuid NOT NULL              -- NN. 메시지가 속한 채널 ID
          REFERENCES channels (id)          -- FK. 채널 참조
              ON DELETE CASCADE,                -- 채널 삭제 시 해당 메시지도 삭제
      author_id  uuid                       -- 작성자 ID. NULL 허용
                             REFERENCES users (id)             -- FK. 작성자 참조
                                 ON DELETE SET NULL                -- 작성자 삭제 시 메시지는 남기고 author_id만 NULL
);

CREATE INDEX IF NOT EXISTS idx_messages_channel_created_id
    ON messages (channel_id, created_at DESC, id DESC);

CREATE TABLE message_attachments (
     message_id    uuid NOT NULL           -- NN. 첨부가 속한 메시지 ID
         REFERENCES messages (id)          -- FK. 메시지 참조
             ON DELETE CASCADE,                -- 메시지 삭제 시 이 연결 행도 삭제
     attachment_id uuid NOT NULL           -- NN. 첨부 파일 ID
         REFERENCES binary_contents (id)   -- FK. 파일 참조
             ON DELETE CASCADE,                -- 파일 삭제 시 이 연결 행도 삭제
     CONSTRAINT uq_message_attachments_attachment_id UNIQUE (attachment_id)
);