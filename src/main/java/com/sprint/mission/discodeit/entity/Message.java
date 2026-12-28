package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Table(name = "messages",
        indexes = @Index(name = "idx_messages_channel_id_created_at", columnList = "channel_id, created_at"))
public class Message extends BaseUpdatableEntity {
    @Column(columnDefinition = "TEXT")
    private String content;

    @ManyToOne(fetch = FetchType.LAZY) // 응답에는 id만 쓰므로 프록시로 충분 (getId()는 조회를 일으키지 않음)
    @JoinColumn(name = "channel_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Channel channel;

    @ManyToOne
    @JoinColumn(name = "author_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private User author;

    // 첨부파일은 메시지와 생명주기를 같이 함: 메시지 저장 시 함께 저장, 메시지 삭제 시 함께 삭제
    @OneToMany(cascade = CascadeType.PERSIST, orphanRemoval = true)
    @JoinTable(name = "message_attachments",
            joinColumns = @JoinColumn(name = "message_id"),
            inverseJoinColumns = @JoinColumn(name = "attachment_id"))
    // @OnDelete(CASCADE)를 붙이면 Hibernate가 삭제를 DB에 맡기고 컬렉션을 불러오지 않아 orphanRemoval이 동작하지 않음
    private List<BinaryContent> attachments = new ArrayList<>();

    public void update(String newContent) {
        if (newContent != null && !newContent.equals(this.content)) {
            this.content = newContent;
        }
    }
}
