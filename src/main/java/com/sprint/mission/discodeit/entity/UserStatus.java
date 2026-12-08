package com.sprint.mission.discodeit.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Table(name = "user_statuses")
@Entity
@Getter
public class UserStatus extends BaseUpdatableEntity {

        @JoinColumn(name = "user_id", nullable = false, unique = true)
        @OneToOne(optional = false)
        @JsonIgnore
        private User user;
        @Column(name = "last_active_at", nullable = false)
        private Instant lastActiveAt;

        protected UserStatus(){
        }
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
