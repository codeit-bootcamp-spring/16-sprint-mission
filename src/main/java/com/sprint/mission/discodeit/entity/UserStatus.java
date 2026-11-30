package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

@Getter
public class UserStatus extends BaseUpdatableEntity {
  private final UUID userId;
  private Instant lastActiveAt;

  private static final Duration ONLINE_THRESHOLD = Duration.ofMinutes(5);

  public UserStatus(UUID userId, Instant lastActiveAt) {
    super();
    this.userId = userId;
    this.lastActiveAt = lastActiveAt;
  }

  public void updateLastActiveAt(Instant lastActiveAt) {
    this.lastActiveAt = lastActiveAt;
    touch();
  }

  public boolean isOnline() {
    return lastActiveAt.isAfter(Instant.now().minus(ONLINE_THRESHOLD));
  }
}
