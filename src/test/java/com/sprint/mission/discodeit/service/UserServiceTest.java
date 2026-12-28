package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.user.DuplicateUserException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.fixture.BinaryContentFixture;
import com.sprint.mission.discodeit.fixture.UserFixture;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.mapper.PageableMapper;
import com.sprint.mission.discodeit.mapper.PageableMapperImpl;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.mapper.UserMapperImpl;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.basic.BasicUserService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private ReadStatusRepository readStatusRepository;

    @Mock
    private UserStatusRepository userStatusRepository;

    @Mock
    private BinaryContentService binaryContentService;

    @Spy
    private PageableMapper pageableMapper = new PageableMapperImpl();

    @Spy
    private UserMapper userMapper = new UserMapperImpl(new BinaryContentMapperImpl());

    @InjectMocks
    private BasicUserService userService;

    // ===== 생성 =====

    @Test
    @DisplayName("프로필 이미지 없이 사용자를 등록한다")
    void create_success_withoutProfile() {
        // given
        UserCreateRequest request = UserFixture.defaultCreateRequest();
        User user = UserFixture.builder().id(UUID.randomUUID()).build();

        given(userRepository.save(any(User.class))).willReturn(user);

        // when
        UserDto result = userService.create(request, null);

        // then
        then(userStatusRepository).should().save(any(UserStatus.class));
        assertThat(result.username()).isEqualTo(request.username());
        assertThat(result.email()).isEqualTo(request.email());
        assertThat(result.online()).isTrue();
        assertThat(result.profile()).isNull();
    }

    @Test
    @DisplayName("프로필 이미지와 함께 사용자를 등록한다")
    void create_success_withProfile() {
        // given
        UserCreateRequest request = UserFixture.defaultCreateRequest();
        MockMultipartFile file = BinaryContentFixture.defaultMultipartFile();
        BinaryContent profile = BinaryContentFixture.builder().id(UUID.randomUUID()).build();
        User user = UserFixture.builder().id(UUID.randomUUID()).profile(profile).build();

        given(binaryContentService.createAndSaveEntityFromMultipartFile(file)).willReturn(profile);
        given(userRepository.save(any(User.class))).willReturn(user);

        // when
        UserDto result = userService.create(request, file);

        // then
        then(binaryContentService).should().createAndSaveEntityFromMultipartFile(file);
        assertThat(result.profile().id()).isEqualTo(profile.getId());
    }

    @Test
    @DisplayName("이미 사용 중인 이메일이면 등록에 실패한다")
    void create_fail_duplicateEmail() {
        // given
        UserCreateRequest request = UserFixture.defaultCreateRequest();
        given(userRepository.existsByEmail(request.email())).willReturn(true);

        // when & then
        assertThatThrownBy(() -> userService.create(request, null))
                .isInstanceOf(DuplicateUserException.class);

        // then
        then(userRepository).should(never()).save(any(User.class));
    }

    @Test
    @DisplayName("이미 사용 중인 이름이면 등록에 실패한다")
    void create_fail_duplicateUsername() {
        // given
        UserCreateRequest request = UserFixture.defaultCreateRequest();
        given(userRepository.existsByUsername(request.username())).willReturn(true);

        // when & then
        assertThatThrownBy(() -> userService.create(request, null))
                .isInstanceOf(DuplicateUserException.class);

        // then
        then(userRepository).should(never()).save(any(User.class));
    }

    // ===== 조회 =====

    @Test
    @DisplayName("ID로 사용자를 조회한다")
    void findById_success() {
        // given
        User user = UserFixture.builder().id(UUID.randomUUID()).build();
        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));

        // when
        UserDto result = userService.findById(user.getId());

        // then
        assertThat(result.id()).isEqualTo(user.getId());
        assertThat(result.username()).isEqualTo(user.getUsername());
    }

    @Test
    @DisplayName("존재하지 않는 사용자는 조회할 수 없다")
    void findById_fail_notFound() {
        // given
        UUID userId = UUID.randomUUID();
        given(userRepository.findById(userId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> userService.findById(userId))
                .isInstanceOf(UserNotFoundException.class);

        // then
        then(userMapper).shouldHaveNoInteractions();
    }

    // ===== 수정 =====

    @Test
    @DisplayName("사용자 정보와 프로필 이미지를 수정한다")
    void update_success() {
        // given
        User user = UserFixture.builder().id(UUID.randomUUID()).build();
        UserUpdateRequest request = UserFixture.defaultUpdateRequest();
        MockMultipartFile file = BinaryContentFixture.defaultMultipartFile();
        BinaryContent profile = BinaryContentFixture.defaultBinaryContent();

        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));
        given(binaryContentService.createAndSaveEntityFromMultipartFile(file)).willReturn(profile);

        // when
        UserDto result = userService.update(user.getId(), request, file);

        // then
        assertThat(result.username()).isEqualTo(request.newUsername());
        assertThat(result.email()).isEqualTo(user.getEmail());
        assertThat(user.getProfile()).isSameAs(profile);
    }

    @Test
    @DisplayName("본인의 이름과 이메일을 유지한 수정은 중복이 아니다")
    void update_success_keepOwnUsernameAndEmail() {
        // given
        User user = UserFixture.builder().id(UUID.randomUUID()).build();
        UserUpdateRequest request =
                new UserUpdateRequest(user.getUsername(), user.getEmail(), "newPassword123");

        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));
        given(userRepository.findByUsername(request.newUsername())).willReturn(Optional.of(user));
        given(userRepository.findByEmail(request.newEmail())).willReturn(Optional.of(user));

        // when
        userService.update(user.getId(), request, null);

        // then
        assertThat(user.getPassword()).isEqualTo(request.newPassword());
        then(binaryContentService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("존재하지 않는 사용자는 수정할 수 없다")
    void update_fail_notFound() {
        // given
        UUID userId = UUID.randomUUID();
        UserUpdateRequest request = UserFixture.defaultUpdateRequest();
        given(userRepository.findById(userId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> userService.update(userId, request, null))
                .isInstanceOf(UserNotFoundException.class);

        // then
        then(binaryContentService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("다른 사용자가 쓰는 이름으로는 수정할 수 없다")
    void update_fail_duplicateUsername() {
        // given
        User user = UserFixture.builder().id(UUID.randomUUID()).build();
        UserUpdateRequest request = UserFixture.defaultUpdateRequest();
        User other = UserFixture.builder().id(UUID.randomUUID()).username(request.newUsername()).build();

        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));
        given(userRepository.findByUsername(request.newUsername())).willReturn(Optional.of(other));

        // when & then
        assertThatThrownBy(() -> userService.update(user.getId(), request, null))
                .isInstanceOf(DuplicateUserException.class);

        // then
        assertThat(user.getUsername()).isNotEqualTo(request.newUsername());
    }

    @Test
    @DisplayName("다른 사용자가 쓰는 이메일로는 수정할 수 없다")
    void update_fail_duplicateEmail() {
        // given
        User user = UserFixture.builder().id(UUID.randomUUID()).build();
        String originalEmail = user.getEmail();
        UserUpdateRequest request = new UserUpdateRequest("이자바", "other@codeit.com", "qwer123@!");
        User other = UserFixture.builder().id(UUID.randomUUID()).email(request.newEmail()).build();

        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));
        given(userRepository.findByUsername(request.newUsername())).willReturn(Optional.empty());
        given(userRepository.findByEmail(request.newEmail())).willReturn(Optional.of(other));

        // when & then
        assertThatThrownBy(() -> userService.update(user.getId(), request, null))
                .isInstanceOf(DuplicateUserException.class);

        // then
        assertThat(user.getEmail()).isEqualTo(originalEmail);
    }

    // ===== 삭제 =====

    @Test
    @DisplayName("사용자와 읽음 상태를 삭제한다")
    void delete_success() {
        // given
        User user = UserFixture.builder()
                .id(UUID.randomUUID())
                .profile(BinaryContentFixture.defaultBinaryContent())
                .build();
        List<ReadStatus> readStatuses = List.of();

        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));
        given(readStatusRepository.findAllByUserId(user.getId())).willReturn(readStatuses);

        // when
        userService.delete(user.getId());

        // then
        then(readStatusRepository).should().deleteAll(readStatuses);
        then(userRepository).should().delete(user);
        assertThat(user.getProfile()).isNull();
    }

    @Test
    @DisplayName("존재하지 않는 사용자는 삭제할 수 없다")
    void delete_fail_notFound() {
        // given
        UUID userId = UUID.randomUUID();
        given(userRepository.findById(userId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> userService.delete(userId))
                .isInstanceOf(UserNotFoundException.class);

        // then
        then(readStatusRepository).should(never()).deleteAll(anyList());
        then(userRepository).should(never()).delete(any(User.class));
    }
}
