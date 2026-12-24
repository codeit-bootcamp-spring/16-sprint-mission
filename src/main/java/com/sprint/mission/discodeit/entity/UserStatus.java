package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "user_statuses")
@Getter // Lombok을 통해 모든 필드의 Getter 메서드를 자동 생성한다.
public class UserStatus extends BaseUpdatableEntity {

    // 사용자 객체를 참조하는 양방향 일대일 연관관계의 주인
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    // 마지막 접속 시각을 저장하는 필드
    @Column(name = "last_active_at", nullable = false)
    private Instant lastActiveAt;

    // JPA에서 엔티티 객체를 생성하기 위한 기본 생성자
    protected UserStatus() {
    }

    // 유저 상태 객체를 생성하고 전달받은 정보를 초기화한다.
    public UserStatus(User user, Instant lastActiveAt) {
        this.user = user;
        this.lastActiveAt = lastActiveAt;
    }

    // 마지막 접속 시각을 갱신한다.
    public void updateLastActiveAt(Instant lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
    }

    // 온라인 상태를 판단한다.
    public boolean isOnline() {
        return !lastActiveAt.isBefore(
                Instant.now().minus(Duration.ofMinutes(5))
        );
    }
}
