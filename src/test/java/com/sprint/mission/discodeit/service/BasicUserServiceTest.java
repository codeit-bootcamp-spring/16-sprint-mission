package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.basic.BasicUserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class BasicUserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserStatusRepository userStatusRepository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private BinaryContentRepository binaryContentRepository;
    @Mock
    private BinaryContentStorage binaryContentStorage;

    @InjectMocks
    private BasicUserService userService;

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("중복이 없으면 사용자를 생성")
        void create_success_withoutProfile() {
            // given
            UserCreateRequest request = new UserCreateRequest("alice", "alice@example.com", "pw123456");
            UserDto expected = mock(UserDto.class);

            given(userRepository.existsByEmail(request.email())).willReturn(false);
            given(userRepository.existsByUsername(request.username())).willReturn(false);
            given(userRepository.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));
            given(userMapper.toDto(any(User.class))).willReturn(expected);

            // when
            UserDto result = userService.create(request, Optional.empty());

            // then
            assertThat(result).isSameAs(expected);
            then(binaryContentRepository).should(never()).save(any());
            then(binaryContentStorage).should(never()).put(any(), any());
            then(userRepository).should().save(any(User.class));
        }

        @Test
        @DisplayName("중복 이메일이면 UserAlreadyExistsException을 던진다")
        void create_duplicateEmail_throwsException() {
            // given
            UserCreateRequest request = new UserCreateRequest("alice", "dup@example.com", "pw123456");
            given(userRepository.existsByEmail(request.email())).willReturn(true);

            // when & then
            assertThatThrownBy(() -> userService.create(request, Optional.<BinaryContentCreateRequest>empty()))
                    .isInstanceOf(UserAlreadyExistsException.class);
            then(userRepository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        @DisplayName("존재하는 사용자면 4개 인자로 update를 호출하고 DTO를 반환")
        void update_success() {
            // given
            UUID userId = UUID.randomUUID();
            UserUpdateRequest request = new UserUpdateRequest("alice2", "alice2@example.com", "newpw123");
            User user = mock(User.class);
            UserDto expected = mock(UserDto.class);

            given(userRepository.findById(userId)).willReturn(Optional.of(user));
            given(userRepository.existsByEmail(request.newEmail())).willReturn(false);
            given(userRepository.existsByUsername(request.newUsername())).willReturn(false);
            given(user.getId()).willReturn(userId);
            given(userMapper.toDto(user)).willReturn(expected);

            // when
            UserDto result = userService.update(userId, request, Optional.empty());

            // then
            assertThat(result).isSameAs(expected);
            then(user).should().update(
                    request.newUsername(),
                    request.newEmail(),
                    request.newPassword(),
                    (BinaryContent) null
            );
        }

        @Test
        @DisplayName("대상 사용자가 없으면 UserNotFoundException을 던진다")
        void update_notFound_throwsException() {
            // given
            UUID userId = UUID.randomUUID();
            UserUpdateRequest request = new UserUpdateRequest("alice2", null, null);
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> userService.update(userId, request, Optional.empty()))
                    .isInstanceOf(UserNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        @DisplayName("존재하는 사용자면 삭제")
        void delete_success() {
            // given
            UUID userId = UUID.randomUUID();
            given(userRepository.existsById(userId)).willReturn(true);
            willDoNothing().given(userRepository).deleteById(userId);

            // when
            userService.delete(userId);

            // then
            then(userRepository).should().deleteById(userId);
        }

        @Test
        @DisplayName("존재하지 않는 사용자면 UserNotFoundException을 던진다")
        void delete_notFound_throwsException() {
            // given
            UUID userId = UUID.randomUUID();
            given(userRepository.existsById(userId)).willReturn(false);

            // when & then
            assertThatThrownBy(() -> userService.delete(userId))
                    .isInstanceOf(UserNotFoundException.class);
            then(userRepository).should(never()).deleteById(any());
        }
    }
}