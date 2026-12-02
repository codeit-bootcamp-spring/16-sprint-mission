package com.sprint.mission.discodeit.entity.base;

import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.time.Instant;

@EnableJpaAuditing
@MappedSuperclass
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
