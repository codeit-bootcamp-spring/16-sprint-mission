package com.sprint.mission.discodeit.entity.base;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass; // 공통 필드를 하위 엔티티에 매핑하기 위해 적용했습니다.
import jakarta.persistence.PrePersist;
import lombok.Getter; // Lombok을 통해 모든 필드의 Getter 메서드를 자동 생성한다.

@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    // 객체의 고유 ID를 저장하는 필드
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    // 객체의 생성 시각을 자동으로 저장하는 필드
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
