package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import lombok.Getter;

@Getter // Lombok을 통해 모든 필드의 Getter 메서드를 자동 생성한다.
public class Message extends BaseUpdatableEntity {

    // 메시지 내용을 저장하는 필드
    private String content;

    // 메시지가 작성된 채널 객체를 참조하는 필드
    private Channel channel;

    // 메시지 작성자 객체를 참조하는 필드
    private User author;

    // 첨부파일의 BinaryContent 객체 목록을 저장하는 필드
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
            throw new IllegalArgumentException("작성자는 필수입니다.");
        }
        if (channel == null) {
            throw new IllegalArgumentException("채널은 필수입니다.");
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
            throw new IllegalArgumentException("메시지 내용을 적어주세요");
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
                ", attachmentCount=" + attachments.size() +
                ", createdAt=" + getCreatedAt() +
                ", updatedAt=" + getUpdatedAt() +
                '}';
    }
}