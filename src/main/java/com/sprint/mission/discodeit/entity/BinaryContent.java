package com.sprint.mission.discodeit.entity;

import lombok.Getter;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@Getter
public class BinaryContent implements Serializable {
    private static final long serialVersionUID = 1L;

    private final UUID id;
    private final Instant createdAt;
    private final String fileName;
    private final String contentType;
    private final long size;
    private final byte[] data;

    public BinaryContent(
            String fileName,
            String contentType,
            byte[] data) {
        this.id = UUID.randomUUID();
        this.createdAt = Instant.now();
        this.fileName = fileName;
        this.contentType = contentType;
        this.data = data.clone();
        this.size = data.length;
    }

    public static BinaryContent restore(BinaryContentMetadata metadata, byte[] data) {
        return new BinaryContent(metadata, data);
    }

    private BinaryContent(BinaryContentMetadata metadata, byte[] data) {
        if (metadata.size() != data.length) {
            throw new IllegalStateException("저장된 파일 크기가 메타데이터와 다릅니다.");
        }
        this.id = metadata.id();
        this.createdAt = metadata.createdAt();
        this.fileName = metadata.fileName();
        this.contentType = metadata.contentType();
        this.size = metadata.size();
        this.data = data.clone();
    }

    public byte[] getData() {
        return data.clone();
    }

}
