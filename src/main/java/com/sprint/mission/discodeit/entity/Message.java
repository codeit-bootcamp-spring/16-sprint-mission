package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "messages")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Message extends BaseUpdatableEntity {
  @Column(columnDefinition = "TEXT")
  private String content;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "channel_id", nullable = false)
  private Channel channel; // 채널ID를 속성으로 삼아야 채널 검증 가능

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "author_id")
  private User author;

  @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
  @JoinTable(
      name = "message_attachments",
      joinColumns = @JoinColumn(name = "message_id"),
      inverseJoinColumns = @JoinColumn(name = "attachment_id"))
  private List<BinaryContent> attachments = new ArrayList<>();

  public Message(User author, Channel channel, String content, List<BinaryContent> attachments) {
    this.author = Objects.requireNonNull(author, "발신자는 필수입니다.");
    this.channel = Objects.requireNonNull(channel, "채널ID는 필수입니다.");
    this.content = content;
    if (attachments != null) {
      this.attachments.addAll(attachments);
    }
  }

  public void update(String content) {
    this.content = content;
  }

  @Override
  public String toString() {
    return "Message{" + "content='" + content + '\'' + '}';
  }
}
