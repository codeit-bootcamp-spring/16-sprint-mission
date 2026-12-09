package com.sprint.mission.discodeit.entity;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.entity.listener.BinaryContentEntityListener;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "binary_contents")
@EntityListeners(BinaryContentEntityListener.class)
@Getter
@JsonPropertyOrder({
        "id",
        "createdAt",
        "fileName",
        "contentType",
        "size"
})
public class BinaryContent extends BaseEntity {

    // 파일 이름을 저장하는 필드
    @Column(name = "file_name", length = 255, nullable = false)
    private String fileName;

    // 파일의 MIME 타입을 저장하는 필드
    @Column(name = "content_type", length = 100, nullable = false)
    private String contentType;

    // 파일 크기를 저장하는 필드
    @Column(name = "size", nullable = false)
    private Long size;

    // JPA에서 엔티티 객체를 생성하기 위한 기본 생성자
    protected BinaryContent() {
    }

    // 바이너리 콘텐츠 객체를 생성하고 전달받은 파일 정보를 초기화한다.
    public BinaryContent(String fileName, String contentType, Long size) {

        super(); // 부모 클래스의 기본 생성자를 호출한다.

        this.fileName = fileName;
        this.contentType = contentType;
        this.size = size;

    }
}
