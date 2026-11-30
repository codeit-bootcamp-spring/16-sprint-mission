package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@NoArgsConstructor
@Getter
@Table(name = "messages")
public class Message extends BaseUpdatableEntity {

    @Column(columnDefinition = "TEXT")
    private String content;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "channel_id", nullable = false)
    private Channel channel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    @OneToMany
    @JoinTable(
            name = "message_attachments",
            joinColumns = @JoinColumn(name = "message_id"),
            inverseJoinColumns = @JoinColumn(name = "attachment_id")
    )
    private List<BinaryContent> attachments;

    private MessageType type;

    public Message(
            String content,
            Channel channel,
            User author,
            List<BinaryContent> attachments,
            MessageType type
    ) {
        super();

        Validation.validateNull(channel, "channel");
        Validation.validateNull(author, "author");
        Validation.validateNull(attachments, "attachments");
        Validation.validateNull(type, "type");

        this.content = content;
        this.channel = channel;
        this.author = author;
        this.attachments = List.copyOf(attachments);
        this.type = type;
    }

    public void updateContent(String content) {
        Validation.validateBlank(content, "content");

        this.content = content;
        super.update();
    }
}
