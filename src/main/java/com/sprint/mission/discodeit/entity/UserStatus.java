package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@Entity
@NoArgsConstructor
@Getter
@Table(name = "user_statuses")
public class UserStatus extends BaseUpdatableEntity {

    private static final Duration ONLINE_THRESHOLD = Duration.ofMinutes(5);

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false)
    private Instant lastActiveAt;

    public UserStatus(User user) {
        Validation.validateNull(user, "user");

        this.user = user;
        this.lastActiveAt = Instant.now();
    }

    public void updateLastActiveAt() {
        updateLastActiveAt(Instant.now());
    }

    public void updateLastActiveAt(Instant newLastActiveAt) {
        Validation.validateNull(newLastActiveAt, "newLastActiveAt");

        this.lastActiveAt = newLastActiveAt;
    }

    public boolean isOnline() {
        Instant now = Instant.now();
        Instant onlineSince = now.minus(ONLINE_THRESHOLD);

        return !lastActiveAt.isBefore(onlineSince)
                && !lastActiveAt.isAfter(now);
    }
}
