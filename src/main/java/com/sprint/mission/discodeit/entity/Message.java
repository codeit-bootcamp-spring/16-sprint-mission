package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;

import java.util.List;

@Getter
public class Message extends BaseUpdatableEntity {
    private User author;
    private Channel channel;
    private String content;
    private List<BinaryContent> attachments;

    public Message(User author, Channel channel, String content, List<BinaryContent> attachments) {
        this.author = author;
        this.content = content;
        this.channel = channel;
        this.attachments = attachments;
    }

    public void update(String newContent) {
        if (newContent != null && !newContent.equals(this.content)) {
            this.content = newContent;
        }
    }
}
