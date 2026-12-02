package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import lombok.Getter;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
@Entity
@Table(name = "user_statuses")
public class UserStatus extends BaseUpdatableEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "last_active_at", nullable = false)
    private Instant lastActiveAt;

    protected UserStatus() {
    }

    public UserStatus(User user, Instant lastActiveAt) {
        super();
        this.user = Objects.requireNonNull(user, "user");
        this.lastActiveAt = lastActiveAt;
        user.attachStatus(this);
    }

    public UUID getUserId() {
        return user.getId();
    }

    public boolean isOnline() {
        return isOnline(lastActiveAt);
    }

    public static boolean isOnline(Instant lastActiveAt) {
        return lastActiveAt != null && !lastActiveAt.isBefore(Instant.now().minus(Duration.ofMinutes(5)));
    }

    public void updateLastActiveAt(Instant lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
        updateUpdatedAt();
    }
}
