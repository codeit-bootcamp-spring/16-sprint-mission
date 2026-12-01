package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Table(name="messages")
public class Message extends BaseUpdatableEntity {

    @Column(columnDefinition = "TEXT")
    private String content;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="channel_id",nullable = false)
    private Channel channel;

    @ManyToOne
    @JoinColumn(name="author_id",nullable = false)
    private User author;

    @OneToMany(fetch = FetchType.LAZY,cascade = CascadeType.ALL,orphanRemoval = true)
    @JoinTable(name="message_attachments",joinColumns=@JoinColumn(name="message_id"),inverseJoinColumns = @JoinColumn(name="attachment_id"))
    private List<BinaryContent> attachments= new ArrayList<>();

    public Message(String content, Channel channel, User author, List<BinaryContent> attachments) {
        this.content = content;
        this.channel = channel;
        this.author = author;
        this.attachments = attachments;
    }

    public void update(String newContent) {
        if (newContent != null && !newContent.equals(this.content)) {
            this.content = newContent;
        }
    }
    public UUID getChannelId() {
        return Optional.ofNullable(this.channel)
                .map(Channel::getId)
                .orElse(null);
    }

    public UUID getAuthorId() {
        return Optional.ofNullable(this.author)
                .map(User::getId)
                .orElse(null);
    }

    public List<UUID> getAttachmentIds() {
        return Optional.ofNullable(this.attachments)
                .orElseGet(List::of)
                .stream()
                .map(BinaryContent::getId)
                .toList();
    }
}
