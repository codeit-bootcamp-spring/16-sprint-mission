package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "user_statuses")
public class UserStatus extends BaseUpdatableEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "last_active_at", nullable = false)
    private Instant lastActiveAt;

    protected UserStatus() {}

    public UserStatus(Instant lastActiveAt) { this.lastActiveAt = lastActiveAt; }
    void setUser(User user) { this.user = user; }
    public void update(Instant lastActiveAt) { this.lastActiveAt = lastActiveAt; }
    public User getUser() { return user; }
    public Instant getLastActiveAt() { return lastActiveAt; }
}
