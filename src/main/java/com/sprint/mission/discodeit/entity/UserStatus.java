package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@Table(name = "user_statuses")
@Entity
@NoArgsConstructor
@Getter
public class UserStatus extends BaseUpdatableEntity {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false)
    private Instant lastActiveAt;

    public UserStatus(User user, Instant lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
        this.user = user;
        if (user != null && user.getStatus() != this) {
            user.setStatus(this);
        }
    }

    public void update(Instant newLastActiveAt) {
        if (newLastActiveAt != null && !newLastActiveAt.equals(this.lastActiveAt)) {
            this.lastActiveAt = newLastActiveAt;
        }
    }

    public boolean isUserActive() {
        if (this.lastActiveAt == null) return false;
        Duration duration = Duration.between(this.lastActiveAt, Instant.now());

        // 최근 5분 이내 활동했으면 활동 중.
        return duration.getSeconds() < 60 * 5;
    }
}
