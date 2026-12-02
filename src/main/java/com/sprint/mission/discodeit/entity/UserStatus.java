package com.sprint.mission.discodeit.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
public class UserStatus extends BaseUpdatableEntity {

        @JsonIgnore
        private User user;
        private Instant lastActiveAt;

        public UserStatus(User user, Instant lastActiveAt) {
                this.user = user;
                this.lastActiveAt = lastActiveAt;
        }

        public boolean isOnline() {
                Instant now = Instant.now();
            return !lastActiveAt.isBefore(now.minusSeconds(300)) && !lastActiveAt.isAfter(now);
        }
        public void update(Instant lastActiveAt) {
                this.lastActiveAt = lastActiveAt;
                updateTime();
        }
        public UUID getUserId() {
                return user.getId();
        }
}
