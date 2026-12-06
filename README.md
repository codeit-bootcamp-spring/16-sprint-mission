### **Tech Stack**

• Language & Framework: Java [17], Spring Boot [4.x.x]
• Data & Persistence: PostgreSQL, Spring Data JPA, Hibernate
• Library & Tools: MapStruct, Gradle

### **Architecture & Key Features**


1. 영속성 계층 전환 및 도메인 모델링

• DDL 및 무결성 설계: schema.sql을 통해 테이블 제약조건(PK, UK, NN, FK)과 참조 무결성(ON DELETE CASCADE / SET NULL)을 반영했습니다.
• JPA Auditing 및 연관관계 매핑: 공통 속성(createdAt, updatedAt)을 BaseEntity로 추상화하고, 엔티티 간 다중성·방향성·생명주기를 고려해 Cascade 및 OrphanRemoval을 설계

2. 바이너리 스토리지 분리 (Storage Abstraction)

• 메타정보와 실제 데이터 분리: DB 부하를 최소화하기 위해 BinaryContent 엔티티는 메타정보(fileName, size, contentType)만 관리하고, 실제 바이트 데이터는 외부 스토리지에 분리 저장합니다.
• 확장 가능한 구조 설계: BinaryContentStorage 인터페이스로 저장 매체를 추상화하고, 프로퍼티(discodeit.storage.type=local) 조건에 따라 빈이 등록되는 로컬 디스크 저장소(LocalBinaryContentStorage)를 구현
• 스트리밍 다운로드: GET /api/binaryContents/{binaryContentId}/download API를 통해 Resource 기반의 파일 다운로드를 지원

3. 계층 분리 및 매핑 자동화

• DTO 기반 계층 분리: Entity 직접 노출로 인한 순환 참조, 민감 정보 유출, OSIV 종료 후 지연 로딩 예외를 방지하기 위해 모든 API 입출력을 DTO로 캡슐화했습니다.
• MapStruct 도입: 반복적인 Entity-DTO 변환 로직을 컴파일 타임에 자동 생성하도록 구성해 코드 가독성과 유지보수성을 높였습니다.

4. 성능 최적화

• OSIV 비활성화 및 트랜잭션 최적화: open-in-view: false 설정으로 DB 커넥션 점유 시간을 단축하고, 조회 비즈니스 로직에 @Transactional(readOnly = true)를 적용해 스냅샷 생성 비용을 절감했습니다.
• N+1 쿼리 개선: 연관 엔티티 조회 시 발생하는 N+1 병목을 식별하고 패치 조인 등을 적용해 쿼리 호출 횟수를 최소화했습니다.
• 커서 기반 페이지네이션: 대량의 메시지 조회 시 데이터 중복·누락 및 오프셋(Offset) 방식의 성능 저하를 방지하기 위해 최근 메시지 50개 단위의 커서 페이지네이션과 제네릭 응답 포맷(PageResponse<T>)을 구현했습니다.









