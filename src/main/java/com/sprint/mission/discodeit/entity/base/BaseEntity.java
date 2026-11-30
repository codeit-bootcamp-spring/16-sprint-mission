package com.sprint.mission.discodeit.entity.base;

import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;

import java.time.Instant;
import java.util.UUID;

@Getter
public abstract class BaseEntity {

    private final UUID id;
    @CreatedDate
    private Instant createdAt;

    protected BaseEntity() {
        this(UUID.randomUUID(), Instant.now());
    }

    protected BaseEntity(UUID id, Instant createdAt) {
        this.id = id;
        this.createdAt = createdAt;
    }
}
