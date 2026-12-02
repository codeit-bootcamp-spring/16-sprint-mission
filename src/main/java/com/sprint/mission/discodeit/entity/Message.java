package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Transient;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Getter
@Entity
@Table(name = "messages")
public class Message extends BaseUpdatableEntity {

    @Column(columnDefinition = "text")
    private String content;

    @Transient
    private boolean deletionPending;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "channel_id", nullable = false)
    private Channel channel;

    @OneToMany
    @JoinTable(
            name = "message_attachments",
            joinColumns = @JoinColumn(name = "message_id", nullable = false),
            inverseJoinColumns = @JoinColumn(name = "attachment_id", nullable = false)
    )
    private List<BinaryContent> attachments = new ArrayList<>();

    protected Message() {
    }

    public Message(String content, User author, Channel channel) {
        this(content, author, channel, List.of());
    }

    public Message(String content, User author, Channel channel, List<BinaryContent> attachments) {
        super();
        this.content = content;
        this.author = author;
        this.channel = Objects.requireNonNull(channel, "channel");
        this.attachments = new ArrayList<>(List.copyOf(attachments));
    }

    public UUID getAuthorId() {
        return author == null ? null : author.getId();
    }

    public UUID getChannelId() {
        return channel.getId();
    }

    public List<BinaryContent> getAttachments() {
        return List.copyOf(attachments);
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
