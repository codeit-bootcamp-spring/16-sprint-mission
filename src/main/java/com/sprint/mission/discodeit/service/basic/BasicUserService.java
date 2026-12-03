package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.UserService;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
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
  private final UserMapper userMapper;
  private final BinaryContentService binaryContentService;

  @Override
  @Transactional
  public UserDto create(
          UserCreateRequest request,
          Optional<BinaryContentCreateRequest> optionalProfileCreateRequest
  ) {
    String username = request.username();
    String email = request.email();

    if (userRepository.existsByEmail(email)) {
      throw new IllegalArgumentException("User with email " + email + " already exists");
    }
    if (userRepository.existsByUsername(username)) {
      throw new IllegalArgumentException("User with username " + username + " already exists");
    }

    BinaryContent profile = optionalProfileCreateRequest
            .map(binaryContentService::create)
            .orElse(null);

    User user = new User(username, email, request.password(), profile);
    user.setStatus(new UserStatus(Instant.now()));

    User savedUser = userRepository.save(user);
    return toDto(savedUser);
  }

  @Override
  public UserDto find(UUID userId) {
    return toDto(findUserOrThrow(userId));
  }

  @Override
  public List<UserDto> findAll() {
    return userRepository.findAll().stream()
            .map(this::toDto)
            .toList();
  }

  @Override
  @Transactional
  public UserDto update(
          UUID userId,
          UserUpdateRequest request,
          Optional<BinaryContentCreateRequest> optionalProfileCreateRequest
  ) {
    User user = findUserOrThrow(userId);

    String newEmail = request.newEmail();
    if (newEmail != null && !newEmail.equals(user.getEmail())
            && userRepository.existsByEmail(newEmail)) {
      throw new IllegalArgumentException("User with email " + newEmail + " already exists");
    }

    String newUsername = request.newUsername();
    if (newUsername != null && !newUsername.equals(user.getUsername())
            && userRepository.existsByUsername(newUsername)) {
      throw new IllegalArgumentException(
              "User with username " + newUsername + " already exists");
    }

    BinaryContent newProfile = optionalProfileCreateRequest
            .map(binaryContentService::create)
            .orElse(null);

    user.update(newUsername, newEmail, request.newPassword(), newProfile);
    return toDto(user);
  }

  @Override
  @Transactional
  public void delete(UUID userId) {
    userRepository.delete(findUserOrThrow(userId));
  }

  private User findUserOrThrow(UUID userId) {
    return userRepository.findById(userId)
            .orElseThrow(() -> new NoSuchElementException(
                    "User with id " + userId + " not found"));
  }

  private UserDto toDto(User user) {
    BinaryContent profile = user.getProfile();
    BinaryContentDto profileDto = profile == null
            ? null
            : binaryContentService.find(profile.getId());

    return userMapper.toDto(user, profileDto);
  }
}