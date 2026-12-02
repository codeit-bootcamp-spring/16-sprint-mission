package com.sprint.mission.discodeit.entity;

import org.springframework.data.annotation.LastModifiedDate;

import java.time.Instant;

import lombok.Getter;

@Getter
public class BaseUpdatableEntity extends Base {
  @LastModifiedDate
  private Instant updatedAt;

  public void updateUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
