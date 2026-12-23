package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.request.users.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.users.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.user.DuplicateEmailException;
import com.sprint.mission.discodeit.exception.user.DuplicateUserException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.*;

// MockitoExtension은 테스트마다 Mock을 준비한다. Spring 서버나 실제 DB를 시작하지 않는다.
/**
 * 회원가입, 정보 수정, 탈퇴 과정에서 사용자 정보와 프로필을 처리하는 규칙을 검증합니다.
 * 비밀번호 인코더와 저장소는 Mockito로 대체합니다.
 */
@DisplayName("사용자 서비스 단위 테스트")
@ExtendWith(MockitoExtension.class)
class BasicUserServiceTest {

    // @Mock은 의존성을 대신하고 @InjectMocks는 이 객체들을 실제 서비스에 주입한다.
    @Mock UserRepository users;
    @Mock BinaryContentRepository files;
    @Mock BinaryContentStorage storage;
    @Mock UserMapper mapper;
    @Mock PasswordEncoder encoder;
    @InjectMocks BasicUserService service;

    private final UUID id = UUID.randomUUID();
    private final String email = "mina@example.org";

    /**
     * 저장 요청에 담긴 사용자를 꺼내 이름과 이메일은 요청값과 같고 비밀번호는 인코더가 반환한 값인지 확인합니다.
     */
    @Test
    @DisplayName("회원가입 시 비밀번호 해시를 저장한다")
    void createUser_storesHashedPassword() {
        // Given — 중복 검사 결과는 boolean Mock의 기본값인 false다. 인코더는 고정된 해시를 반환하게 한다.
        UserCreateRequest request = new UserCreateRequest("mina", email, "secret");
        UserDto expected = new UserDto(id, "mina", email, null, true);
        given(encoder.encode("secret")).willReturn("hash");
        // willAnswer는 호출 시점에 실행된다. save에 전달된 첫 번째 인자를 그대로 돌려준다.
        given(users.save(any(User.class))).willAnswer(call -> call.getArgument(0));
        given(mapper.toDto(any(User.class))).willReturn(expected);

        // When — 프로필 없이 회원가입을 요청한다.
        UserDto result = service.createUser(request, null);

        // Then — ArgumentCaptor로 save에 전달된 User를 꺼내 원문 대신 인코더의 반환값이 들어갔는지 확인한다.
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        then(users).should().save(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("mina");
        assertThat(saved.getValue().getEmail()).isEqualTo(email);
        assertThat(saved.getValue().getPassword()).isEqualTo("hash");
        assertThat(result).isEqualTo(expected);
    }

    /**
     * 이름 중복을 확인한 시점에서 가입 처리가 중단되어 비밀번호 인코더와 저장 메서드가 호출되지 않는지 확인합니다.
     */
    @Test
    @DisplayName("이미 등록된 사용자 이름으로는 가입할 수 없다")
    void createUser_rejectsDuplicateUsername() {
        // Given — 같은 이름이 이미 등록된 상황을 existsByUsername의 반환값으로 재현한다.
        UserCreateRequest request = new UserCreateRequest("mina", email, "secret");
        given(users.existsByUsername("mina")).willReturn(true);

        // When — 람다 안에서 가입을 요청하면 assertThatThrownBy가 발생한 예외를 잡는다.
        assertThatThrownBy(() -> service.createUser(request, null))
                // Then — 예외 타입을 확인하고, 중복 검사에서 멈춰 저장과 해시 계산이 생략됐는지 검증한다.
                .isInstanceOf(DuplicateUserException.class);
        // never()는 지정한 메서드의 호출 횟수가 0인지, shouldHaveNoInteractions()는 Mock 전체가 사용되지 않았는지 확인한다.
        then(users).should(never()).save(any());
        then(encoder).shouldHaveNoInteractions();
    }

    /**
     * 수정 요청에서 생략한 값이 기존 사용자에게 그대로 남는지 확인합니다.
     * 기존 해시를 다시 인코딩하는 실수도 검사합니다.
     */
    @Test
    @DisplayName("이름만 수정하면 이메일과 비밀번호 해시는 유지된다")
    void updateUser_preservesEmailAndPasswordHashWhenRenamed() {
        // Given — 기존 사용자를 조회하도록 설정하고, 변경하지 않을 이메일과 비밀번호에는 null을 전달한다.
        User user = new User("mina", email, "hash", null);
        given(users.findById(id)).willReturn(Optional.of(user));
        UserUpdateRequest request = new UserUpdateRequest("newName", null, null);
        UserDto expected = new UserDto(id, "newName", email, null, true);
        given(mapper.toDto(user)).willReturn(expected);

        // When — 새 이름만 지정해 사용자 정보를 수정한다.
        UserDto result = service.updateUser(id, request, null);

        // Then — Mapper의 응답과 실제 엔티티를 함께 확인한다. 기존 해시는 다시 인코딩하지 않아야 한다.
        assertThat(result).isEqualTo(expected);
        assertThat(user.getUsername()).isEqualTo("newName");
        assertThat(user.getEmail()).isEqualTo(email);
        assertThat(user.getPassword()).isEqualTo("hash");
        then(encoder).shouldHaveNoInteractions();
    }

    /**
     * 본인을 제외한 중복 검사에서 같은 이메일을 발견하면 예외가 발생하고 엔티티의 이메일은 바뀌지 않아야 합니다.
     */
    @Test
    @DisplayName("다른 사용자의 이메일로 변경하면 기존 이메일이 유지된다")
    void updateUser_rejectsEmailUsedByAnotherUser() {
        // Given — 본인 ID를 제외하고도 새 이메일을 사용하는 다른 계정이 있다고 가정한다.
        User user = new User("mina", email, "hash", null);
        UserUpdateRequest request = new UserUpdateRequest(null, "other@example.org", null);
        given(users.findById(id)).willReturn(Optional.of(user));
        given(users.existsByEmailAndIdNot(request.newEmail(), id)).willReturn(true);

        // When — 중복된 이메일로 변경을 요청한다.
        assertThatThrownBy(() -> service.updateUser(id, request, null))
                // Then — 중복 예외가 발생하고 기존 엔티티의 이메일은 그대로여야 한다.
                .isInstanceOf(DuplicateEmailException.class);
        assertThat(user.getEmail()).isEqualTo(email);
    }

    /**
     * 사용자가 프로필을 참조하므로 사용자 삭제와 {@code flush()}가 프로필 메타데이터 삭제보다 먼저 호출되는지 확인합니다.
     */
    @Test
    @DisplayName("탈퇴 시 사용자 삭제를 반영한 뒤 프로필을 삭제한다")
    void deleteUser_flushesUserDeletionBeforeDeletingProfile() {
        // Given — 프로필 메타데이터를 참조하는 사용자를 준비해 프로필 삭제 분기까지 실행되도록 한다.
        BinaryContent profile = new BinaryContent("a.png", "image/png", 10L);
        User user = new User("mina", email, "hash", profile);
        given(users.findById(id)).willReturn(Optional.of(user));

        // When — 프로필이 있는 사용자를 삭제한다.
        service.deleteUser(id);

        // Then — inOrder로 사용자 삭제, flush, 프로필 삭제 순서를 검증한다. 실제 외래 키 처리는 DB 테스트의 범위다.
        // 프로필을 참조하는 사용자 행이 먼저 삭제되어야 한다.
        InOrder order = inOrder(users, files);
        then(users).should(order).delete(user);
        then(users).should(order).flush();
        then(files).should(order).delete(profile);
    }

    /**
     * 사용자 조회에 실패하면 사용자 삭제를 시도하지 않고 프로필 저장소에도 접근하지 않는지 확인합니다.
     */
    @Test
    @DisplayName("존재하지 않는 사용자를 삭제하면 예외가 발생한다")
    void deleteUser_skipsDeletionWhenUserIsMissing() {
        // Given — Optional.empty()로 해당 ID의 사용자가 없는 상황을 만든다.
        given(users.findById(id)).willReturn(Optional.empty());

        // When — 존재하지 않는 사용자의 삭제를 요청한다.
        assertThatThrownBy(() -> service.deleteUser(id))
                // Then — 사용자 조회 예외가 발생하고 사용자와 프로필 모두 삭제를 시도하지 않아야 한다.
                .isInstanceOf(UserNotFoundException.class);
        then(users).should(never()).delete(any());
        then(files).shouldHaveNoInteractions();
    }
}
