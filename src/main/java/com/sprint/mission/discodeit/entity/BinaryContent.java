package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "binary_contents")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BinaryContent extends BaseEntity {

  @Column(length = 255, nullable = false)
  private String fileName;

  @Column(columnDefinition = "BIGINT", nullable = false)
  private long size;

  @Column(length = 100, nullable = false)
  private String contentType;

  @Column(columnDefinition = "BYTEA", nullable = false)
  private byte[] bytes;

  public BinaryContent(String fileName, String contentType, byte[] bytes) {
    this.fileName = fileName;
    this.contentType = contentType;
    this.bytes = bytes.clone();
    this.size = bytes.length;
  }

  public byte[] getBytes() {
    return bytes.clone();
  }
}
