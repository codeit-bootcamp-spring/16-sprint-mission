package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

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
        if (newLastActiveAt != null && !newLastActiveAt.equals(lastActiveAt)) {
            this.lastActiveAt = newLastActiveAt;
        }
    }

    public boolean isUserActive() {
        if (lastActiveAt == null) return false;
        Duration duration = Duration.between(lastActiveAt, Instant.now());

        // 최근 5분 이내 활동했으면 활동 중.
        return duration.getSeconds() < 60 * 5;
    }
}
