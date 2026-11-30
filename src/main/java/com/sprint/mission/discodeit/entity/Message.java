package com.sprint.mission.discodeit.entity;

import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "messages")
@NoArgsConstructor
@Getter
public class Message extends BaseUpdatableEntity {
  @Column(nullable = true)
  private String content;
  @ManyToOne
  @JoinColumn(name = "channel_id", nullable = false)
  private Channel channel;
  @ManyToOne
  @JoinColumn(name = "author_id", nullable = true)
  private User author;
  @OneToMany
  @JoinColumn(name = "message_id", nullable = false)
  private List<BinaryContent> attachments;

  public Message(List<BinaryContent> attachments, User author, Channel channel, String content) {
    this.attachments = attachments;
    this.author = author;
    this.channel = channel;
    this.content = content;
  }

  public void update(String newContent) {
    boolean anyValueUpdated = false;
    if (newContent != null && !newContent.equals(this.content)) {
      this.content = newContent;
      anyValueUpdated = true;
    }

    if (anyValueUpdated) {
      updateUpdatedAt();
    }
  }
}
