package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
public class UserStatus extends BaseUpdatableEntity {

    private final User user;
    private Instant lastActiveAt;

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
        return !lastActiveAt.isBefore(Instant.now().minus(Duration.ofMinutes(5)));
    }

    public void updateLastActiveAt(Instant lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
        updateUpdatedAt();
    }
}
