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

  public Channel(ChannelType type, String name, String description) {
    if (type == ChannelType.PUBLIC) validateName(name);
    this.type = type;
    this.name = name;
    this.description = description;
  }

  public void update(String name, String description) {
    if (name != null) {
      validateName(name);
      this.name = name;
    }
    if (description != null) {
      this.description = description;
    }
  }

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
