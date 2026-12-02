package com.sprint.mission.discodeit.entity;


import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;

import java.util.List;
import java.util.UUID;

@Getter
public class Message extends BaseUpdatableEntity {


    private String content;
    private User author;
    private Channel channel;
    private List<BinaryContent> attachments;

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
