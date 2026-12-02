package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseEntity;
import lombok.Getter;


@Getter
public final class BinaryContent extends BaseEntity {

    private final String fileName;
    private final String contentType;
    private final byte[] bytes;

    public BinaryContent(String fileName, String contentType, byte[] bytes) {

        this.fileName = fileName;
        this.contentType = contentType;
        this.bytes = (bytes == null) ? new byte[0] : bytes.clone();
    }

    //얘는  Lombok한테 시키면  배열 그대로 반환해서 따로 만듬
    public byte[] getBytes() {
        return this.bytes.clone();
    }

    public long getSize() {
        return bytes.length;
    }

}
