package com.sprint.mission.discodeit.entity.base;

import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;

import java.time.Instant;
import java.util.UUID;
import java.io.Serializable;

@Getter
public abstract class BaseEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    private final UUID id;
    @CreatedDate
    private Instant createdAt;


    public BaseEntity(){
        this.id = UUID.randomUUID();
        this.createdAt = Instant.now();
    }

}

