package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseEntity;
import lombok.Getter;

@Getter
public class BinaryContent extends BaseEntity {
    private final String fileName;
    private final String contentType;
    private final long size;
    private final byte[] data;

    public BinaryContent(
            String fileName,
            String contentType,
            byte[] data) {
        this.fileName = fileName;
        this.contentType = contentType;
        this.data = data.clone();
        this.size = data.length;
    }

    public static BinaryContent restore(BinaryContentMetadata metadata, byte[] data) {
        return new BinaryContent(metadata, data);
    }

    private BinaryContent(BinaryContentMetadata metadata, byte[] data) {
        super(metadata.id(), metadata.createdAt());
        if (metadata.size() != data.length) {
            throw new IllegalStateException("저장된 파일 크기가 메타데이터와 다릅니다.");
        }
        this.fileName = metadata.fileName();
        this.contentType = metadata.contentType();
        this.size = metadata.size();
        this.data = data.clone();
    }

    public byte[] getData() {
        return data.clone();
    }

}
