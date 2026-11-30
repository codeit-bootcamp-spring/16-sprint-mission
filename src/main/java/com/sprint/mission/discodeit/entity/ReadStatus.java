package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@NoArgsConstructor
@Getter
@Table(
        name = "read_statuses",
        uniqueConstraints = {@UniqueConstraint(columnNames = {"user_id", "channel_id"})}
)
public class ReadStatus extends BaseUpdatableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "channel_id", nullable = false)
    private Channel channel;

    @Column(nullable = false)
    private Instant lastReadAt;

    public ReadStatus(User user, Channel channel, Instant lastReadAt) {
        Validation.validateNull(user, "user");
        Validation.validateNull(channel, "channel");

        this.user = user;
        this.channel = channel;
        this.lastReadAt = lastReadAt != null
                ? lastReadAt
                : Instant.now();
    }

    public void updateLastReadAt(Instant newLastReadAt) {
        this.lastReadAt = newLastReadAt;
        super.update();
    }
}
