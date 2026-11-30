package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseEntity;
import lombok.Getter;

@Getter
public class BinaryContent extends BaseEntity {
  private final String fileName;
  private final String contentType;
  private final long size;
  private final byte[] bytes;

  public BinaryContent(String fileName, String contentType, byte[] bytes) {
    super();
    this.fileName = fileName;
    this.contentType = contentType;
    this.bytes = bytes.clone();
    this.size = bytes.length;
  }

  public byte[] getBytes() {
    return bytes.clone();
  }
}
