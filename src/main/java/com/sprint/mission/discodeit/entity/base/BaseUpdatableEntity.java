package com.sprint.mission.discodeit.entity.base;

import org.springframework.data.annotation.LastModifiedDate;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;

@Getter
@MappedSuperclass
public abstract class BaseUpdatableEntity extends BaseEntity {

    // 객체의 마지막 수정 시각을 자동으로 저장하는 필드
    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;
}
