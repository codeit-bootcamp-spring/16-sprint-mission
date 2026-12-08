package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "messages")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Message extends BaseUpdatableEntity {

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "channel_id", nullable = false)
    private Channel channel;

    @OneToMany(
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @JoinTable(
            name = "message_attachments",
            joinColumns = @JoinColumn(name = "message_id"),
            inverseJoinColumns = @JoinColumn(
                    name = "attachment_id",
                    unique = true
            )
    )
    private List<BinaryContent> attachments = new ArrayList<>();

    public Message(String content, User author, Channel channel) {
        super();

        validateContent(content);
        validateRequired(author, "작성자");
        validateRequired(channel, "채널");

        this.content = content;
        this.author = author;
        this.channel = channel;
    }

    // 외부에서 첨부파일 목록을 직접 수정하지 못하도록 보호
    public List<BinaryContent> getAttachments() {
        return Collections.unmodifiableList(attachments);
    }

    public void update(String content) {
        validateContent(content);
        this.content = content;
    }

    public void addAttachment(BinaryContent attachment) {
        if (attachment == null) {
            throw new IllegalArgumentException("첨부파일은 필수입니다.");
        }

        if (!attachments.contains(attachment)) {
            attachments.add(attachment);
        }
    }

    public void removeAttachment(BinaryContent attachment) {
        attachments.remove(attachment);
    }

    private void validateContent(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("메시지 내용은 필수입니다.");
        }
    }

    private void validateRequired(Object value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + "은(는) 필수입니다.");
        }
    }
}