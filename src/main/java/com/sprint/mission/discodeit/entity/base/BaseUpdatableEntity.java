package com.sprint.mission.discodeit.entity.base;

import lombok.Getter;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.Instant;

@Getter
public class BaseUpdatableEntity extends BaseEntity {
    @LastModifiedDate
    private Instant updatedAt;

    public BaseUpdatableEntity(){
        this.updatedAt = getCreatedAt();
    }
    protected void updateTime(){
        this.updatedAt = Instant.now();
    }

}
