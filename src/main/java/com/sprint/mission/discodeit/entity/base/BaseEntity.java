package com.sprint.mission.discodeit.entity.base;

import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;
import java.io.Serializable;

@EntityListeners(AuditingEntityListener.class)
@MappedSuperclass
@Getter
public abstract class BaseEntity implements Serializable {
    private static final long serialVersionUID = 1L;


    @Id
    private final UUID id;
    @CreatedDate
    private Instant createdAt;


    public BaseEntity(){
        this.id = UUID.randomUUID();
        this.createdAt = Instant.now();
    }

}

