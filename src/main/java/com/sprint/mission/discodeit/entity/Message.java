package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Getter
public class Message extends BaseUpdatableEntity {

    private String content;
    private boolean deletionPending;
    private final User author;
    private final Channel channel;

    private final List<BinaryContent> attachments;

    public Message(String content, User author, Channel channel) {
        this(content, author, channel, List.of());
    }

    public Message(String content, User author, Channel channel, List<BinaryContent> attachments) {
        super();
        this.content = content;
        this.author = author;
        this.channel = Objects.requireNonNull(channel, "channel");
        this.attachments = List.copyOf(attachments);
    }

    public UUID getAuthorId() {
        return author == null ? null : author.getId();
    }

    public UUID getChannelId() {
        return channel.getId();
    }

    public List<UUID> getAttachmentIds() {
        return attachments.stream().map(BinaryContent::getId).toList();
    }

    public void markDeletionPending() {
        deletionPending = true;
    }

    public void cancelDeletionPending() {
        deletionPending = false;
    }

    public void update(String content) {
        this.content = content;
        updateUpdatedAt();
    }
}
