package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
public class ReadStatus extends BaseUpdatableEntity {

    private final User user;
    private final Channel channel;
    private Instant lastReadAt;

    public ReadStatus(User user, Channel channel, Instant lastReadAt) {
        super();
        this.user = Objects.requireNonNull(user, "user");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.lastReadAt = lastReadAt;
    }

    public UUID getUserId() {
        return user.getId();
    }

    public UUID getChannelId() {
        return channel.getId();
    }

    public void updateLastReadAt(Instant lastReadAt) {
        this.lastReadAt = lastReadAt;
        updateUpdatedAt();
    }
}
