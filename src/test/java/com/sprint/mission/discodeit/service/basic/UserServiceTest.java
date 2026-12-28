package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    private final UUID userId = UUID.randomUUID();
    private final UserDto.CreateRequest createRequest =
            new UserDto.CreateRequest("김지태", "old@example.com", "oldPassword1!");
    private final UserDto.UpdateRequest updateRequest =
            new UserDto.UpdateRequest("유지태", "new@example.com", "newPassword1!");
    private final BinaryContentDto.Request profileRequest =
            new BinaryContentDto.Request("photo.jpg", "image/jpeg", new byte[]{1, 2, 3}, 3L);
    private final UserDto.Response response =
            new UserDto.Response(userId, "김지태", "old@example.com", null, true);

    @Mock
    private UserRepository userRepository;

    @Mock
    private BinaryContentRepository binaryContentRepository;

    @Mock
    private BinaryContentStorage storage;

    @Mock
    private UserMapper mapper;

    @InjectMocks
    private BasicUserService userService;

    @Test
    @DisplayName("유저명과 이메일이 중복되지 않을 경우 가입 성공")
    void create_success_test() {
        // given
        User newUser = new User();
        User savedUser = new User();
        BinaryContent savedProfile = givenSavedProfile();
        when(userRepository.existsByUsernameOrEmail(createRequest.getUsername(), createRequest.getEmail()))
                .thenReturn(false);
        when(mapper.toEntity(createRequest)).thenReturn(newUser);
        when(userRepository.save(newUser)).thenReturn(savedUser);
        when(mapper.toDto(savedUser)).thenReturn(response);

        // when
        UserDto.Response result = userService.create(createRequest, profileRequest);

        // then
        assertSame(response, result);
        assertNotNull(newUser.getUserStatus());
        assertSame(savedProfile, newUser.getProfile());
        verify(storage).put(savedProfile.getId(), profileRequest.getBytes());
    }

    @Test
    @DisplayName("프로필이 없을 경우 프로필을 저장하지 않고 가입 성공")
    void create_without_profile_success_test() {
        // given
        User newUser = new User();
        when(userRepository.existsByUsernameOrEmail(createRequest.getUsername(), createRequest.getEmail()))
                .thenReturn(false);
        when(mapper.toEntity(createRequest)).thenReturn(newUser);
        when(userRepository.save(newUser)).thenReturn(newUser);
        when(mapper.toDto(newUser)).thenReturn(response);

        // when
        UserDto.Response result = userService.create(createRequest, null);

        // then
        assertSame(response, result);
        assertNull(newUser.getProfile());
        verifyNoInteractions(binaryContentRepository, storage);
    }

    @Test
    @DisplayName("유저명이나 이메일이 중복될 경우 가입 실패")
    void create_duplicate_fail_test() {
        // given
        when(userRepository.existsByUsernameOrEmail(createRequest.getUsername(), createRequest.getEmail()))
                .thenReturn(true);

        // when, then
        assertThrows(UserAlreadyExistsException.class, () -> userService.create(createRequest, profileRequest));
        verify(userRepository, never()).save(any());
        verifyNoInteractions(binaryContentRepository, storage);
    }

    @Test
    @DisplayName("유저명과 이메일이 중복되지 않을 경우 갱신 성공")
    void update_success_test() {
        // given
        User user = givenExistingUser();
        User updatedUser = new User();
        BinaryContent savedProfile = givenSavedProfile();
        when(userRepository.existsByUsernameAndIdNot(updateRequest.getNewUsername(), userId)).thenReturn(false);
        when(userRepository.existsByEmailAndIdNot(updateRequest.getNewEmail(), userId)).thenReturn(false);
        when(userRepository.save(user)).thenReturn(updatedUser);
        when(mapper.toDto(updatedUser)).thenReturn(response);

        // when
        UserDto.Response result = userService.update(userId, profileRequest, updateRequest);

        // then
        assertSame(response, result);
        assertEquals("유지태", user.getUsername());
        assertEquals("new@example.com", user.getEmail());
        assertEquals("newPassword1!", user.getPassword());
        assertSame(savedProfile, user.getProfile());
        verify(storage).put(savedProfile.getId(), profileRequest.getBytes());
    }

    @Test
    @DisplayName("새 프로필이 없을 경우 기존 프로필을 유지하고 갱신 성공")
    void update_without_profile_success_test() {
        // given
        User user = givenExistingUser();
        BinaryContent oldProfile = new BinaryContent("old.jpg", 1L, "image/jpeg");
        user.setProfile(oldProfile);
        when(userRepository.existsByUsernameAndIdNot(updateRequest.getNewUsername(), userId)).thenReturn(false);
        when(userRepository.existsByEmailAndIdNot(updateRequest.getNewEmail(), userId)).thenReturn(false);
        when(userRepository.save(user)).thenReturn(user);
        when(mapper.toDto(user)).thenReturn(response);

        // when
        UserDto.Response result = userService.update(userId, null, updateRequest);

        // then
        assertSame(response, result);
        assertSame(oldProfile, user.getProfile());
        verifyNoInteractions(binaryContentRepository, storage);
    }

    @Test
    @DisplayName("해당 id의 유저가 존재하지 않을 경우 갱신 실패")
    void update_user_not_found_fail_test() {
        // given
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // when, then
        assertThrows(UserNotFoundException.class,
                () -> userService.update(userId, profileRequest, updateRequest));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("다른 유저와 유저명이 중복될 경우 갱신 실패")
    void update_duplicate_username_fail_test() {
        // given
        User user = givenExistingUser();
        when(userRepository.existsByUsernameAndIdNot(updateRequest.getNewUsername(), userId)).thenReturn(true);

        // when
        UserAlreadyExistsException exception = assertThrows(UserAlreadyExistsException.class,
                () -> userService.update(userId, profileRequest, updateRequest));

        // then
        assertEquals("username", exception.getDetails().get("duplicateField"));
        assertEquals("김지태", user.getUsername());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("다른 유저와 이메일이 중복될 경우 갱신 실패")
    void update_duplicate_email_fail_test() {
        // given
        User user = givenExistingUser();
        when(userRepository.existsByUsernameAndIdNot(updateRequest.getNewUsername(), userId)).thenReturn(false);
        when(userRepository.existsByEmailAndIdNot(updateRequest.getNewEmail(), userId)).thenReturn(true);

        // when
        UserAlreadyExistsException exception = assertThrows(UserAlreadyExistsException.class,
                () -> userService.update(userId, profileRequest, updateRequest));

        // then
        assertEquals("email", exception.getDetails().get("duplicateField"));
        assertEquals("old@example.com", user.getEmail());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("해당 id의 유저가 존재할 경우 삭제 성공")
    void delete_success_test() {
        // given
        givenExistingUser();

        // when
        userService.delete(userId);

        // then
        verify(userRepository).deleteById(userId);
    }

    @Test
    @DisplayName("해당 id의 유저가 존재하지 않을 경우 삭제 실패")
    void delete_user_not_found_fail_test() {
        // given
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // when, then
        assertThrows(UserNotFoundException.class, () -> userService.delete(userId));
        verify(userRepository, never()).deleteById(any());
    }

    private User givenExistingUser() {
        User user = new User();
        user.setUsername("김지태");
        user.setEmail("old@example.com");
        user.setPassword("oldPassword1!");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        return user;
    }

    // ID는 DB가 발급하는 값이라 테스트에서는 필드에 직접 넣는다
    private BinaryContent givenSavedProfile() {
        BinaryContent savedProfile = new BinaryContent("photo.jpg", 3L, "image/jpeg");
        ReflectionTestUtils.setField(savedProfile, "id", UUID.randomUUID());
        when(binaryContentRepository.save(any(BinaryContent.class))).thenReturn(savedProfile);
        return savedProfile;
    }
}
