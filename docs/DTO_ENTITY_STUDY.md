# DTO 적극 도입하기

## 1. Entity와 DTO의 차이

Entity는 JPA에서 데이터베이스 테이블과 매핑되는 객체로, 데이터를 저장하거나 조회하고 비즈니스 로직을 처리하는 데 사용된다.

DTO(Data Transfer Object)는 계층 간 데이터를 전달하기 위한 객체이다. Entity의 모든 데이터를 전달하는 것이 아니라, 요청이나 응답에 필요한 데이터만 담아서 전달할 수 있다.

처음에는 Entity에 이미 필요한 정보가 있는데 DTO를 따로 만들어야 하는 이유가 궁금했다. 하지만 Entity를 그대로 Controller에 전달하고 API 응답으로 반환하면 여러 가지 문제가 발생할 수 있다는 것을 알게 되었다.

## 2. Entity를 Controller까지 그대로 노출했을 때 발생할 수 있는 문제점

### 2-1. 민감한 정보 노출

Entity에는 클라이언트에게 공개할 필요가 없는 정보도 포함되어 있을 수 있다.

예를 들어 Discodeit 프로젝트의 `User` Entity에는 비밀번호가 존재한다. Entity를 그대로 반환하면 비밀번호 해시값까지 응답에 포함될 수 있다. DTO를 사용하면 사용자 이름, 이메일 등 응답에 필요한 정보만 전달할 수 있다.

### 2-2. Entity와 API 사이의 결합도 증가

Entity를 그대로 반환하면 Entity의 필드가 추가되거나 변경되었을 때 API 응답 구조도 함께 변경될 수 있다. 이 경우 데이터베이스와 관련된 변경 사항이 프론트엔드에도 영향을 줄 수 있다.

DTO를 사용하면 Entity와 API 응답 구조를 분리할 수 있어 이러한 영향을 줄일 수 있다.

### 2-3. 순환 참조 문제

JPA에서 양방향 연관관계가 설정되어 있는 Entity를 JSON으로 변환할 때 서로의 객체를 계속 참조하는 문제가 발생할 수 있다.

Discodeit 프로젝트의 `User`와 `UserStatus`를 예로 들면 다음과 같다.

```text
User → UserStatus → User → UserStatus → ...
```

이처럼 순환 참조가 발생하면 JSON 변환 과정에서 오류가 발생할 수 있다. DTO에 필요한 정보만 담으면 이러한 문제를 방지할 수 있다.

### 2-4. 지연 로딩과 N+1 문제

Entity를 JSON으로 변환하는 과정에서 연관된 Entity에 접근하면 지연 로딩으로 인해 추가 SQL이 실행될 수 있다. 여러 Entity를 조회하는 경우 N+1 문제가 발생할 수도 있다.

또한 영속성 컨텍스트가 종료된 상태에서 초기화되지 않은 연관 객체에 접근하면 `LazyInitializationException`이 발생할 수 있다.

DTO를 사용하면 필요한 데이터를 정해진 범위에서 조회하고 전달하도록 구성할 수 있다. 다만 DTO를 사용한다고 해서 N+1 문제가 자동으로 해결되는 것은 아니며, 조회 방식도 함께 고려해야 한다.

### 2-5. 불필요한 데이터 전송

Entity를 그대로 반환하면 클라이언트가 사용하지 않는 정보까지 전달될 수 있다. 이로 인해 응답 크기가 커지고 불필요한 네트워크 사용이 발생할 수 있다.

예를 들어 `BinaryContent` Entity에는 실제 파일 데이터인 `bytes`가 포함되어 있다. 파일의 이름이나 크기만 필요한 상황에서도 전체 Entity를 반환하면 실제 바이너리 데이터까지 전송될 수 있다.

## 3. DTO 도입 시 보일러플레이트 코드가 증가하는 이유

보일러플레이트 코드(Boilerplate Code)는 비슷한 형태로 반복해서 작성해야 하는 코드를 의미한다.

DTO를 사용하면 Entity를 DTO로 변환하는 코드가 필요하기 때문에 반복적인 코드가 증가할 수 있다.

```java
private BinaryContentDto toDto(BinaryContent binaryContent) {
    return new BinaryContentDto(
            binaryContent.getId(),
            binaryContent.getFileName(),
            binaryContent.getSize(),
            binaryContent.getContentType()
    );
}
```

위 코드는 `BinaryContent` Entity에서 필요한 정보만 가져와 DTO로 변환하는 예시이다. Entity와 DTO의 종류가 많아질수록 이러한 변환 코드도 많아질 수 있다.

이러한 반복적인 코드를 줄이기 위해 MapStruct를 사용할 수 있다. MapStruct는 컴파일 시점에 객체 간 매핑 구현 코드를 자동으로 생성해 주는 라이브러리이다.

## 4. DTO를 적극적으로 도입했을 때 얻을 수 있는 이점

| 장점 | 설명 |
| --- | --- |
| 보안성 | 비밀번호 등 민감한 정보를 응답에서 제외할 수 있다. |
| 결합도 감소 | Entity와 API 응답 구조를 분리할 수 있다. |
| 유지보수성 | Entity가 변경되더라도 API에 미치는 영향을 줄일 수 있다. |
| 순환 참조 방지 | 필요한 연관 데이터만 전달할 수 있다. |
| 데이터 전송량 감소 | 불필요한 데이터가 응답에 포함되는 것을 방지할 수 있다. |
| 유효성 검사 | 요청 DTO를 통해 입력값을 검증할 수 있다. |
| 관심사 분리 | 데이터 관리와 데이터 전달의 역할을 구분할 수 있다. |

DTO를 활용할 경우 다음과 같은 구조로 데이터를 전달할 수 있다.

```text
Repository → Service → Controller → Client
   Entity    Entity → DTO    DTO       DTO
```

Repository에서 조회한 Entity를 Service에서 DTO로 변환하고, Controller에서는 DTO를 응답으로 반환하는 방식이다.

## 5. 정리 및 느낀 점

Entity를 그대로 반환하면 별도의 변환 코드가 필요하지 않아 편리하지만, 민감한 정보 노출이나 순환 참조, 지연 로딩, API 구조 변경 등의 문제가 발생할 수 있다.

반면 DTO를 사용하면 객체를 변환하는 코드가 추가되지만, 필요한 데이터만 전달할 수 있고 Entity와 API의 역할을 분리할 수 있다는 장점이 있다.

이번 내용을 정리하면서 DTO는 단순히 데이터를 전달하는 객체가 아니라, 내부 데이터 구조를 외부로부터 분리하고 유지보수하기 좋은 구조를 만들기 위해 사용한다는 것을 알게 되었다. 반복적인 변환 코드는 MapStruct를 활용하여 줄일 수 있으므로, 코드가 늘어나더라도 DTO를 적극적으로 도입하는 것이 좋다고 생각한다.
