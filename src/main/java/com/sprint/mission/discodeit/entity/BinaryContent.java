package com.sprint.mission.discodeit.entity;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.sprint.mission.discodeit.entity.base.BaseEntity;

import lombok.Getter;

@Getter // Lombok을 통해 모든 필드의 Getter 메서드를 자동 생성한다.
@JsonPropertyOrder({
        "id",
        "createdAt",
        "fileName",
        "contentType",
        "size",
        "bytes"
})
public class BinaryContent extends BaseEntity {

    // 파일 이름을 저장하는 필드
    private String fileName;

    // 파일의 MIME 타입을 저장하는 필드
    private String contentType;

    // 파일 크기를 저장하는 필드
    private Long size;

    // 실제 바이너리 데이터를 저장하는 필드
    private byte[] bytes;

    // JPA에서 엔티티 객체를 생성하기 위한 기본 생성자
    protected BinaryContent() {
    }

    // 바이너리 콘텐츠 객체를 생성하고 전달받은 파일 정보를 초기화한다.
    public BinaryContent(String fileName, String contentType,
                         Long size, byte[] bytes) {
        super(); // 부모 클래스의 기본 생성자를 호출한다.

        this.fileName = fileName;
        this.contentType = contentType;
        this.size = size;
        this.bytes = bytes.clone();
    }

    /* ## 이해하면 좋은 핵심 내용 ##

    생성 시점 - 외부 배열 보호
    외부 배열 -> bytes.clone() -> 내부 배열

    조회 시점 - 내부 배열 보호
    내부 배열 -> getBytes() 복사 -> 외부 반환 배열

    즉, 이런 방식을 "방어적 복사(Defensive Copy)" 라고 합니다.
    내부 바이트 배열의 변경을 방지하기 위해 복사본을 반환한다. */
    public byte[] getBytes() {
        return bytes.clone();
    }
}