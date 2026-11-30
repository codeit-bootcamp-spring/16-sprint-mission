package com.sprint.mission.discodeit.entity.base;

import lombok.Getter;

import java.time.Instant;

@Getter
public abstract class BaseUpdatableEntity extends BaseEntity {

    private Instant updatedAt = getCreatedAt();

    protected void updateUpdatedAt() {
        updatedAt = Instant.now();
    }
}
