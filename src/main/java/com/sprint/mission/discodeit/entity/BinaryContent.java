package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Table(name = "binary_contents")
@Entity
@NoArgsConstructor
@Getter
public class BinaryContent extends BaseEntity {
    @Column(length = 255, nullable = false)
    private String fileName;

    @Column(nullable = false)
    private byte[] bytes;

    @Column(nullable = false)
    private Long size;

    @Column(length = 100, nullable = false)
    private String contentType;

    public BinaryContent(String fileName, byte[] bytes, Long size, String contentType) {
        this.fileName = fileName;
        this.bytes = bytes;
        this.size = size;
        this.contentType = contentType;
    }
}
