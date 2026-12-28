# Discodeit API 명세 (1.1)

원본: `~/Downloads/api-docs_1.1.json` (OpenAPI, 서버 `http://localhost:8080`). 2026-12-22에 정리했다.

API, DTO, 예외, `ErrorCode` 관련 작업을 할 때 이 명세와 비교하고, 코드가 명세와 다르면 사용자에게 알린다.
명세에 맞추려고 코드를 임의로 바꾸지 않는다.

## 엔드포인트

`(m)`은 `multipart/form-data`, 나머지 본문은 `application/json`이다. `*`는 필수 파트다. 쿼리 파라미터는 모두 필수이고, id는 모두 UUID다.

| 메서드·경로 | 요청 | 성공 | 실패 |
|---|---|---|---|
| GET `/api/users` | - | 200 `UserDto[]` | - |
| POST `/api/users` | (m) `userCreateRequest*`, `profile` | 201 `UserDto` | 400 email/username 중복 |
| PATCH `/api/users/{userId}` | (m) `userUpdateRequest*`, `profile` | 200 `UserDto` | 404 User 없음, 400 email/username 중복 |
| DELETE `/api/users/{userId}` | - | 204 | 404 User 없음 |
| PATCH `/api/users/{userId}/userStatus` | `UserStatusUpdateRequest` | 200 `UserStatusDto` | 404 UserStatus 없음 |
| POST `/api/auth/login` | `LoginRequest` | 200 `UserDto` | 404 User 없음, 400 비밀번호 불일치 |
| GET `/api/channels` | query `userId` | 200 `ChannelDto[]` | - |
| POST `/api/channels/public` | `PublicChannelCreateRequest` | 201 `ChannelDto` | - |
| POST `/api/channels/private` | `PrivateChannelCreateRequest` | 201 `ChannelDto` | - |
| PATCH `/api/channels/{channelId}` | `PublicChannelUpdateRequest` | 200 `ChannelDto` | 404 Channel 없음, 400 Private Channel 수정 불가 |
| DELETE `/api/channels/{channelId}` | - | 204 | 404 Channel 없음 |
| GET `/api/messages` | query `channelId`, `pageable` | 200 `PageResponse` | - |
| POST `/api/messages` | (m) `messageCreateRequest*`, `attachments[]` | 201 `MessageDto` | 404 Channel 또는 Author 없음 |
| PATCH `/api/messages/{messageId}` | `MessageUpdateRequest` | 200 `MessageDto` | 404 Message 없음 |
| DELETE `/api/messages/{messageId}` | - | 204 | 404 Message 없음 |
| GET `/api/readStatuses` | query `userId` | 200 `ReadStatusDto[]` | - |
| POST `/api/readStatuses` | `ReadStatusCreateRequest` | 201 `ReadStatusDto` | 404 Channel 또는 User 없음, 400 이미 존재 |
| PATCH `/api/readStatuses/{readStatusId}` | `ReadStatusUpdateRequest` | 200 `ReadStatusDto` | 404 ReadStatus 없음 |
| GET `/api/binaryContents` | query `binaryContentIds` (배열) | 200 `BinaryContentDto[]` | - |
| GET `/api/binaryContents/{binaryContentId}` | - | 200 `BinaryContentDto` | 404 BinaryContent 없음 |
| GET `/api/binaryContents/{binaryContentId}/download` | - | 200 파일 (binary) | - |

## 요청 스키마

- `UserCreateRequest`: username, email, password
- `UserUpdateRequest`: newUsername, newEmail, newPassword
- `UserStatusUpdateRequest`: newLastActiveAt
- `LoginRequest`: username, password
- `PublicChannelCreateRequest`: name, description
- `PrivateChannelCreateRequest`: participantIds (UUID[])
- `PublicChannelUpdateRequest`: newName, newDescription
- `MessageCreateRequest`: content, channelId, authorId
- `MessageUpdateRequest`: newContent
- `ReadStatusCreateRequest`: userId, channelId, lastReadAt
- `ReadStatusUpdateRequest`: newLastReadAt
- `Pageable`: page, size, sort (string[])

## 응답 스키마

- `UserDto`: id, username, email, profile (`BinaryContentDto`), online
- `UserStatusDto`: id, userId, lastActiveAt
- `ChannelDto`: id, type (PUBLIC, PRIVATE), name, description, participants (`UserDto[]`), lastMessageAt
- `MessageDto`: id, createdAt, updatedAt, content, channelId, author (`UserDto`), attachments (`BinaryContentDto[]`)
- `ReadStatusDto`: id, userId, channelId, lastReadAt
- `BinaryContentDto`: id, fileName, size (int64), contentType
- `PageResponse`: content (object[]), number (int32), size (int32), hasNext, totalElements (int64)

## 오류 메시지 예시

- `User with id {userId} not found` (Channel, Author, Message, ReadStatus, BinaryContent도 같은 형식)
- `UserStatus with userId {userId} not found`
- `User with username {username} not found`
- `User with email {email} already exists`
- `ReadStatus with userId {userId} and channelId {channelId} already exists`
- `Private channel cannot be updated`
- `Wrong password`

## 주의: 메시지 목록 페이징

명세는 페이지 번호 방식(`page`, `number`)이다. 코드가 커서 방식이면 명세에 맞추기 전에 먼저 사용자에게 확인한다.
