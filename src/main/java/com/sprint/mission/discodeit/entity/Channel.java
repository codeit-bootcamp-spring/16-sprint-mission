package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.*;
import java.util.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "channels")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Channel extends BaseUpdatableEntity {

  @Column(length = 100)
  private String name;

  @Column(length = 500)
  private String description;

  @Enumerated(EnumType.STRING)
  @Column(length = 10, nullable = false)
  private ChannelType type;

  //  private final Set<UUID> users = new HashSet<>();
  //  private final List<UUID> messages = new ArrayList<>();

  public Channel(ChannelType type, String name, String description) {
    if (type == ChannelType.PUBLIC) validateName(name);
    this.type = type;
    this.name = name;
    this.description = description;
  }

  //  public Set<UUID> getUsers() {
  //    return Collections.unmodifiableSet(users);
  //  }
  //
  //  public List<UUID> getMessages() {
  //    return Collections.unmodifiableList(messages);
  //  }
  //
  //  public boolean hasUser(UUID userId) {
  //    return users.contains(userId);
  //  }

  public void update(String name, String description) {
    if (name != null) {
      validateName(name);
      this.name = name;
    }
    if (description != null) {
      this.description = description;
    }
  }

  //  public void addUser(UUID userId) {
  //    if (!users.add(userId)) {
  //      throw new IllegalArgumentException("이미 가입된 채널입니다.");
  //    }
  //  }
  //
  //  public void removeUser(UUID userId) {
  //    if (!users.remove(userId)) {
  //      throw new IllegalArgumentException("채널 멤버가 아닙니다.");
  //    }
  //  }
  //
  //  public void addMessage(UUID messageId) {
  //    messages.add(messageId);
  //  }
  //
  //  public void removeMessage(UUID messageId) {
  //    messages.remove(messageId);
  //  }

  @Override
  public String toString() {
    return "Channel{"
        + "name='"
        + name
        + '\''
        + ", description='"
        + description
        + '\''
        + ", type="
        + type
        + '}';
  }

  private static void validateName(String name) {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("채널명은 필수입니다.");
    }
  }
}
