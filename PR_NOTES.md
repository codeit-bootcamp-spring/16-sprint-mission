## 연관관계 매핑 정보

| 엔티티 관계 | 다중성 | 방향성 | 부모-자식 관계 | 연관관계의 주인 |
|---|---|---|---|---|
| User : BinaryContent(profile) | N:1 (사용자 프로필 0..1) | User → BinaryContent 단방향 | 참조 관계; 삭제 시 FK SET NULL | User |
| User : UserStatus | 1:1 | 양방향 | User: 부모, UserStatus: 자식 | UserStatus |
| User : ReadStatus | 1:N | ReadStatus → User 단방향 | User: 부모, ReadStatus: 자식 | ReadStatus |
| Channel : ReadStatus | 1:N | ReadStatus → Channel 단방향 | Channel: 부모, ReadStatus: 자식 | ReadStatus |
| Channel : Message | 1:N | Message → Channel 단방향 | Channel: 부모, Message: 자식 | Message |
| User : Message(author) | 1:N (작성자 0..1) | Message → User 단방향 | User: 부모, Message: 자식 | Message |
| Message : BinaryContent(attachments) | 1:N (연결 테이블) | Message → BinaryContent 단방향 | Message: 부모, BinaryContent: 자식 | Message |

## DTO 사용 이유

엔티티를 API 응답에 그대로 노출하면 비밀번호 같은 민감정보가 유출될 수 있고, 엔티티 관계가 JSON 직렬화에 그대로 노출되어 순환 참조가 발생할 수 있습니다. 또한 API 스키마가 DB 내부 구현에 결합되며, `spring.jpa.open-in-view=false` 환경에서 지연 로딩이 끝난 뒤 LazyInitializationException이 발생할 수 있습니다. 별도 DTO는 응답 구조를 안정적으로 유지하고 필요한 값만 선택적으로 전달할 수 있습니다. Mapper를 사용하면 변환 로직을 서비스 계층에서 분리하고 중복 코드를 줄일 수 있습니다.

## 파일 저장소

`BinaryContent`는 파일 이름/크기/유형만 PostgreSQL에 저장합니다. 바이너리 본문은 설정한 `discodeit.storage.local.root-path` 아래 UUID 이름의 파일로 저장하며, `GET /api/binaryContents/{id}/download`로 다운로드할 수 있습니다.

## 페이징

`MessageRepository`에서 `Slice<Message>`를 가져와 최신순 50개로 반환합니다. `PageResponseMapper.fromSlice`는 `totalElements=null`로 변환하여 불필요한 COUNT 쿼리를 하지 않습니다.
