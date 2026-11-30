package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import lombok.Getter;

import java.time.Duration;
import java.time.Instant;

@Getter // Lombok을 통해 모든 필드의 Getter 메서드를 자동 생성한다.
public class UserStatus extends BaseUpdatableEntity {

    // 사용자 객체를 참조하는 필드
    private User user;

    // 마지막 접속 시각을 저장하는 필드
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