package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.DuplicateEmailException;
import com.sprint.mission.discodeit.exception.DuplicateUsernameException;
import com.sprint.mission.discodeit.exception.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicUserService implements UserService {
  private final UserRepository userRepository;
  private final ReadStatusRepository readStatusRepository;
  private final UserStatusRepository userStatusRepository;
  private final BinaryContentRepository binaryContentRepository;
  private final BinaryContentStorage binaryContentStorage;
  private final UserMapper userMapper;

  @Transactional
  @Override
  public UserDto create(
      UserCreateRequest request, Optional<BinaryContentCreateRequest> profileRequest) {
    if (userRepository.existsByEmail(request.email()))
      throw new DuplicateEmailException("이미 존재하는 이메일입니다.");
    if (userRepository.existsByUsername(request.username()))
      throw new DuplicateUsernameException("이미 존재하는 이름입니다.");

    BinaryContent profile =
        profileRequest
            .map(p -> {
              BinaryContent saved =
                  binaryContentRepository.save(
                      new BinaryContent(p.fileName(), p.contentType(), (long) p.bytes().length));
              binaryContentStorage.put(saved.getId(), p.bytes());
              return saved;
            })
            .orElse(null);

    User user =
        userRepository.save(
            new User(request.username(), request.email(), request.password(), profile));

    userStatusRepository.save(new UserStatus(user, Instant.now()));
    return userMapper.toDto(user);
  }

  @Override
  public UserDto findById(UUID id) {
    User user = getUserOrThrow(id);
    return userMapper.toDto(user);
  }

  @Override
  public List<UserDto> findAll() {
    return userRepository.findAll().stream().map(userMapper::toDto).toList();
  }

  @Override
  public List<UserDto> findAllByChannelId(UUID channelId) {
    return readStatusRepository.findAllByChannelId(channelId).stream()
        .map(ReadStatus::getUser)
        .map(userMapper::toDto)
        .toList();
  }

  @Transactional
  @Override
  public UserDto update(
      UUID id, UserUpdateRequest request, Optional<BinaryContentCreateRequest> profileRequest) {
    User user = getUserOrThrow(id);

    String username = request.newUsername() != null ? request.newUsername() : user.getUsername();
    String email = request.newEmail() != null ? request.newEmail() : user.getEmail();
    String password = request.newPassword() != null ? request.newPassword() : user.getPassword();

    if (!username.equals(user.getUsername()) && userRepository.existsByUsername(username)) {
      throw new DuplicateUsernameException("이미 존재하는 이름입니다.");
    }

    if (!email.equals(user.getEmail()) && userRepository.existsByEmail(email)) {
      throw new DuplicateEmailException("이미 존재하는 이메일입니다.");
    }

    user.update(username, email, password);

    profileRequest.ifPresent(p -> {
      BinaryContent saved =
          binaryContentRepository.save(
              new BinaryContent(p.fileName(), p.contentType(), (long) p.bytes().length));
      binaryContentStorage.put(saved.getId(), p.bytes());
      user.updateProfile(saved);
    });

    return userMapper.toDto(user);
  }

  @Transactional
  @Override
  public void delete(UUID id) {
    User user = getUserOrThrow(id);
    userRepository.delete(user);
  }

  private User getUserOrThrow(UUID id) {
    return userRepository
        .findById(id)
        .orElseThrow(() -> new UserNotFoundException("존재하지 않는 사용자입니다."));
  }
}
