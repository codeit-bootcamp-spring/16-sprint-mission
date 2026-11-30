package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseEntity;
import lombok.Getter;

@Getter
public class BinaryContent extends BaseEntity {
    private String fileName;
    private byte[] bytes;
    private Long size;
    private String contentType;

    public BinaryContent(String fileName, byte[] bytes, Long size, String contentType) {
        this.fileName = fileName;
        this.bytes = bytes;
        this.size = size;
        this.contentType = contentType;
    }
}
