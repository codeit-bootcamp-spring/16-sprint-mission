package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.exception.message.MessageAuthorRequiredException;
import com.sprint.mission.discodeit.exception.message.MessageChannelRequiredException;
import com.sprint.mission.discodeit.exception.message.MessageContentRequiredException;
import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "messages")
@Getter // Lombok을 통해 모든 필드의 Getter 메서드를 자동 생성한다.
public class Message extends BaseUpdatableEntity {

    // 메시지 내용을 저장하는 필드
    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    // 메시지가 작성된 채널을 참조하는 단방향 다대일 연관관계
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "channel_id", nullable = false)
    private Channel channel;

    // 메시지 작성자를 참조하는 단방향 다대일 연관관계
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    // 첨부파일 객체 목록을 참조하는 단방향 일대다 연관관계
    // 여러 메시지의 첨부파일을 일괄 조회하여 N+1 문제를 완화한다.
    @BatchSize(size = 100)
    @OneToMany(
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @JoinTable(
            name = "message_attachments",
            joinColumns = @JoinColumn(
                    name = "message_id",
                    nullable = false
            ),
            inverseJoinColumns = @JoinColumn(
                    name = "attachment_id",
                    nullable = false,
                    unique = true
            )
    )
    private List<BinaryContent> attachments = new ArrayList<>();

    // JPA에서 엔티티 객체를 생성하기 위한 기본 생성자
    protected Message() {
    }

    public Message(String content, User author,
                   Channel channel, List<BinaryContent> attachments) {
        super(); // 부모 클래스의 기본 생성자를 호출한다.

        // 이미지 첨부만으로도 메시지를 생성할 수 있어야 하므로
        // 메시지 내용에 대한 null 및 공백 검사는 적용하지 않는다.

        if (author == null) {
            throw new MessageAuthorRequiredException();
        }
        if (channel == null) {
            throw new MessageChannelRequiredException();
        }

        // 검사가 끝나면 전달받은 메시지 내용을 필드에 저장한다.
        this.content = content;
        this.author = author;
        this.channel = channel;

        // 첨부파일 객체 목록을 복사하여 저장한다.
        this.attachments = attachments == null
                ? new ArrayList<>() : new ArrayList<>(attachments);
    }

    // 첨부파일 객체 목록을 외부에서 직접 변경하지 못하도록 한다.
    public List<BinaryContent> getAttachments() {
        return Collections.unmodifiableList(attachments);
    }

    // 전달받은 메시지 내용으로 현재 객체의 내용을 변경한다.
    public void changeContent(String content) {

        // 메시지 내용이 null 이거나 공백이면 예외 처리한다.
        if (content == null || content.isBlank()) {
            throw new MessageContentRequiredException();
        }

        this.content = content;
    }

    @Override
    public String toString() {
        return "Message{" +
                "id=" + getId() +
                ", content='" + content + '\'' +
                ", authorId=" + (author == null ? null : author.getId()) +
                ", channelId=" + (channel == null ? null : channel.getId()) +
                ", createdAt=" + getCreatedAt() +
                ", updatedAt=" + getUpdatedAt() +
                '}';
    }
}
