package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@Getter
@Entity
@Table(name = "user_statuses")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserStatus extends BaseUpdatableEntity {

    private static final Duration ONLINE_THRESHOLD =
            Duration.ofMinutes(5);

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "last_active_at", nullable = false)
    private Instant lastActiveAt;

    public UserStatus(User user) {
        super();

        if (user == null) {
            throw new IllegalArgumentException("사용자는 필수입니다.");
        }

        this.user = user;
        this.lastActiveAt = Instant.now();

        user.updateStatus(this);
    }

    public void updateLastActiveAt(Instant lastActiveAt) {
        if (lastActiveAt == null) {
            throw new IllegalArgumentException("마지막 접속 시간은 필수입니다.");
        }

        this.lastActiveAt = lastActiveAt;
    }

    public boolean isOnline() {
        Instant now = Instant.now();

        return !lastActiveAt.isBefore(now.minus(ONLINE_THRESHOLD))
                && !lastActiveAt.isAfter(now);
    }
}