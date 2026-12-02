package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseEntity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@NoArgsConstructor
@Getter
@Table(name = "binary_contents")
public class BinaryContent extends BaseEntity {

    @Schema(example = "profile.png")
    @Column(nullable = false, length = 255)
    private String fileName;

    @Schema(example = "1024")
    @Column(nullable = false)
    private Long size;

    @Schema(example = "image/png")
    @Column(nullable = false, length = 100)
    private String contentType;

//    @Schema(example = "aGVsbG8=")
//    @Column(nullable = false)
//    private byte[] bytes;

    public BinaryContent(
            String fileName,
            Long size,
            String contentType
    ) {
        Validation.validateNull(fileName, "fileName");
        Validation.validateNull(size, "size");
        Validation.validateNull(contentType, "contentType");
//        Validation.validateNull(bytes, "bytes");

        this.fileName = fileName;
//        this.size = (long) bytes.length;
        this.size = size;
        this.contentType = contentType;
//        this.bytes = bytes.clone();
    }

//    public byte[] getBytes() {
//        return bytes.clone();
//    }
}