# Discodeit — Spring Data JPA 전체 교체용 프로젝트

이 ZIP은 **Spring Data JPA + PostgreSQL 기반 Discodeit 전체 참조 구현**입니다. Java 소스, Controller, Service, Repository, DTO, Mapper, Storage, SQL, 설정, 프론트엔드 v1.1.4 빌드본, API 참고 JSON 및 Gradle 실행 스크립트가 들어 있습니다.

> **검증 범위:** 사용자가 제공한 API v1.1 명세와 기존에 작성한 JPA 구현본을 바탕으로 구성했습니다. 실제 GitHub 저장소 최신 버전의 원본을 가져오지는 못했습니다. 현재 도구 환경에는 Gradle 배포판/의존성과 PostgreSQL 서버가 없어 Gradle 빌드와 DB 통합 테스트는 실행하지 못했습니다. `./gradlew clean build`를 로컬에서 확인하세요.

## 기존 IntelliJ Git 프로젝트를 통째로 덮어쓸 때 (macOS)

1. 기존 `16-sprint-mission` 프로젝트에서 작업 파일을 커밋하거나 백업합니다.
2. **이 ZIP은 기존 프로젝트 폴더 바깥에 별도로 압축 해제합니다.**
3. Finder에서 기존 Git 프로젝트의 정확한 전체 경로를 확인합니다.
4. 압축 해제한 폴더의 터미널에서 다음처럼 실행합니다.

   ```bash
   bash replace-existing-project.sh '/Users/사용자명/IdeaProjects/16-sprint-mission'
   ```

   위 경로는 **예시**입니다. 본인의 실제 프로젝트 경로로 바꾸세요. 스크립트는 기존 소스를 형제 폴더에 백업한 뒤 `src/main/java/com/sprint/mission/discodeit`, `src/main/resources`, `src/test`를 새 코드로 교체합니다. `.git`과 기존 Gradle Wrapper JAR는 유지합니다. `build.gradle`, `settings.gradle`, `.gitignore`는 새 버전으로 덮어씁니다.

5. IntelliJ로 기존 프로젝트를 다시 열고 Gradle Sync 후 `./gradlew clean build`를 실행합니다.

**주의:** Finder에서 ZIP의 파일을 기존 프로젝트에 단순 복사하는 방법은 이전 JCF/File Java 파일들을 자동 삭제하지 않으므로 중복 클래스/Bean이 남습니다. 완전 교체를 원하면 제공 스크립트를 쓰거나, 기존 Java 패키지를 백업한 다음 직접 삭제하고 새 소스를 복사하세요.

## Gradle Wrapper

- 기존 프로젝트에 `gradle/wrapper/gradle-wrapper.jar`가 있으면 그대로 유지합니다.
- 새 프로젝트 폴더로 단독 실행할 경우 `./gradlew`는 JAR이 없을 때 macOS/Linux에서 Gradle **9.2.1**을 공식 배포 서버에서 자동 다운로드합니다. **최초 1회 인터넷 연결 필요**합니다. 이 스크립트는 표준 Gradle Wrapper JAR를 포함한 배포본이 아니며, 해당 바이너리는 사용자의 기존 프로젝트에서 유지하는 방식입니다.
- 사용자가 Windows에서 완전히 새로운 폴더로 실행하려면 Gradle Wrapper JAR를 추가하거나 설치된 Gradle을 사용해야 합니다.

## DB 최초 생성

PostgreSQL이 설치 및 실행 중이어야 합니다. `postgres` DB에 관리자 권한으로 접속하여 한 번만 실행합니다.

```sql
CREATE USER discodeit_user WITH PASSWORD 'discodeit1234';
CREATE DATABASE discodeit OWNER discodeit_user;
```

SQL은 별도로 실행하세요. 기존 계정/DB가 이미 있다면 다시 만들지 않습니다. `schema.sql`은 테이블 생성용이지 DB/계정 생성용이 아닙니다.

프로그램을 실행하면 `src/main/resources/schema.sql`을 적용하고 Hibernate는 `ddl-auto: validate`로 구조를 검증합니다. 이 파일은 **새 빈 `discodeit` 데이터베이스**를 전제로 하며 마이그레이션 파일이 아닙니다. 로컬 파일은 `data/binary/<UUID>`로 저장됩니다.

## 확인

```bash
./gradlew clean build
./gradlew bootRun
```

- 프론트엔드: `http://localhost:8080/`
- Swagger: `http://localhost:8080/swagger-ui/index.html`
- 다운로드: `GET /api/binaryContents/{binaryContentId}/download`
- 메시지: `GET /api/messages?channelId=<UUID>&page=0` — 최신순 50개 `PageResponse<MessageDto>`

## 제한 사항

- 비밀번호는 BCrypt 해시로 저장하지만 로그인은 세션/토큰 기반 인증까지 구현한 서비스는 아닙니다.
- 로컬 파일 시스템과 DB 트랜잭션은 하나의 원자적 트랜잭션이 아닙니다. 업로드 처리 중 롤백되거나 파일이 삭제되면 고아 파일 정리 로직이 추가로 필요합니다.
- `schema.sql`과 JPA 제약 조건 및 연관관계에 대한 실제 통합 검증은 필요합니다.
- 참조 파일: `reference/api-docs_1.1.json`, `reference/0-Sprint-Mission-Front-1.1.4.zip`.
