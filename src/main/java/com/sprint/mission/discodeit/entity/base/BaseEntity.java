package com.sprint.mission.discodeit.entity.base;

import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
public abstract class BaseEntity {

    private final UUID id;
    private final Instant createdAt;

    protected BaseEntity() {
        this(UUID.randomUUID(), Instant.now());
    }

    protected BaseEntity(UUID id, Instant createdAt) {
        this.id = id;
        this.createdAt = createdAt;
    }
}
