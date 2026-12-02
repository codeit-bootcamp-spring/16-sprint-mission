package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;

import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "messages")
@Getter
public class Message extends BaseUpdatableEntity {

    @Column(columnDefinition = "text")
    private String content;

    @ManyToOne
    @JoinColumn(name = "author_id")
    private User author;

    @ManyToOne(optional = false)
    @JoinColumn(name = "channel_id", nullable = false)
    private Channel channel;

    @OneToMany
    @JoinTable(name = "message_attachments",
            joinColumns = @JoinColumn(name = "message_id", nullable = false),
            inverseJoinColumns = @JoinColumn(name = "attachment_id", nullable = false))
    private List<BinaryContent> attachments;

    protected Message() {
    }

    public Message(String content, User author, Channel channel, List<BinaryContent> attachments) {
        this.content = content;
        this.author = author;
        this.channel = channel;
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

    public void update(String content) {
        this.content = content;
        updateTime();
    }
}