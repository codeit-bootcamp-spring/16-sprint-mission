package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.*;
import java.util.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseUpdatableEntity {

  @Column(length = 50, nullable = false, unique = true)
  private String username;

  @Column(length = 100, nullable = false, unique = true)
  private String email;

  @Column(length = 60, nullable = false)
  private String password;

  @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
  @JoinColumn(name = "profile_id", unique = true)
  private BinaryContent profile;

  //  private final Set<UUID> channels = new HashSet<>();
  //  private final List<UUID> messages = new ArrayList<>();

  public User(String username, String email, String password, BinaryContent profile) {
    validate(username, email, password);
    this.username = username;
    this.email = email;
    this.password = password;
    this.profile = profile;
  }

  //  public Set<UUID> getChannels() {
  //    return Collections.unmodifiableSet(channels);
  //  }
  //
  //  public List<UUID> getMessages() {
  //    return Collections.unmodifiableList(messages);
  //  }
  //
  //  public boolean hasChannel(UUID channelId) {
  //    return channels.contains(channelId);
  //  }

  public void update(String username, String email, String password) {
    validate(username, email, password);
    this.username = username;
    this.email = email;
    this.password = password;
  }

  public void updateProfile(BinaryContent profile) {
    this.profile = profile;
  }

  //  public void addChannel(UUID channelId) {
  //    if (!channels.add(channelId)) {
  //      throw new IllegalArgumentException("이미 가입된 채널입니다.");
  //    }
  //  }
  //
  //  public void removeChannel(UUID channelId) {
  //    if (!channels.remove(channelId)) {
  //      throw new IllegalArgumentException("가입하지 않은 채널입니다.");
  //    }
  //  }

  //  public void addMessage(UUID messageId) {
  //    messages.add(messageId);
  //  }
  //
  //  public void removeMessage(UUID messageId) {
  //    messages.remove(messageId);
  //  }

  @Override
  public String toString() {
    return "User{" + "username='" + username + '\'' + ", email='" + email + '\'' + '}';
  }

  private static void validate(String username, String email, String password) {
    if (username == null || username.isBlank()) {
      throw new IllegalArgumentException("이름은 필수입니다.");
    }

    if (email == null || email.isBlank()) {
      throw new IllegalArgumentException("이메일은 필수입니다.");
    }

    if (password == null || password.isBlank()) {
      throw new IllegalArgumentException("비밀번호는 필수입니다.");
    }

    if (password.length() < 8) {
      throw new IllegalArgumentException("비밀번호는 8자 이상이어야 합니다.");
    }
  }
}
