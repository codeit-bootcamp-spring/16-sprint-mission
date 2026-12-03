package com.sprint.mission.discodeit.entity.base;

import org.springframework.data.annotation.LastModifiedDate;

import java.time.Instant;

import jakarta.persistence.MappedSuperclass;
import lombok.Getter;

@Getter
@MappedSuperclass
public class BaseUpdatableEntity extends BaseEntity {
  @LastModifiedDate
  private Instant updatedAt;

  public void updateUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
