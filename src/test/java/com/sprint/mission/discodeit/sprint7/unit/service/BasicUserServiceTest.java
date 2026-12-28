package com.sprint.mission.discodeit.sprint7.unit.service;

import com.sprint.mission.discodeit.dto.UserCreateRequest;
import com.sprint.mission.discodeit.dto.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.mapper.UserMapperImpl;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.basic.AccountPasswords;
import com.sprint.mission.discodeit.service.basic.BasicUserService;
import com.sprint.mission.discodeit.service.basic.UserDtoReader;
import com.sprint.mission.discodeit.exception.ErrorCode;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.BDDMockito.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

class BasicUserServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final UserDtoReader reader = mock(UserDtoReader.class);
    private final AccountPasswords passwords = mock(AccountPasswords.class);
    private final BasicUserService service = new BasicUserService(
            users, mock(BinaryContentService.class), reader,
            new UserMapperImpl(new BinaryContentMapperImpl()), passwords);

    @Test
    void createSavesUserWithEncodedPassword() {
        var request = new UserCreateRequest("alice", "alice@example.com", "raw-password", null);
        given(passwords.encode(request.password())).willReturn("encoded-password");
        given(users.saveAndFlush(any(User.class))).willAnswer(call -> call.getArgument(0));

        var result = service.create(request);

        assertEquals(request.username(), result.username());
        assertEquals(request.email(), result.email());
        then(users).should().saveAndFlush(argThat(user ->
                user.getId().equals(result.id()) && "encoded-password".equals(user.getPassword())));
    }

    @Test
    void createRejectsDuplicateUsernameWithoutSaving() {
        var request = new UserCreateRequest("alice", "alice@example.com", "raw-password", null);
        given(users.existsByUsernameIgnoreCase(request.username())).willReturn(true);

        var error = assertThrows(UserAlreadyExistsException.class, () -> service.create(request));

        assertEquals(ErrorCode.DUPLICATE_USER, error.getErrorCode());
        assertEquals("username", error.getDetails().get("field"));
        then(users).should(never()).saveAndFlush(any(User.class));
    }

    @Test
    void updateChangesUsernameAndKeepsEmail() {
        var user = new User("before", "alice@example.com", "encoded-password");
        given(users.findById(user.getId())).willReturn(Optional.of(user));
        given(reader.findById(user.getId())).willAnswer(call ->
                new UserMapperImpl(new BinaryContentMapperImpl()).toDto(user));

        var result = service.update(new UserUpdateRequest(user.getId(), "after", null, null, null));

        assertEquals("after", user.getUsername());
        assertEquals("alice@example.com", user.getEmail());
        assertEquals(user.getId(), result.id());
        assertEquals("after", result.username());
        then(users).should().flush();
    }

    @Test
    void updateRejectsMissingUserWithoutFlushing() {
        var id = UUID.randomUUID();
        given(users.findById(id)).willReturn(Optional.empty());

        var error = assertThrows(UserNotFoundException.class,
                () -> service.update(new UserUpdateRequest(id, "after", null, null, null)));

        assertEquals(id, error.getDetails().get("userId"));
        then(users).should(never()).flush();
    }

    @Test
    void deleteRemovesExistingUser() {
        var user = new User("alice", "alice@example.com", "encoded-password");
        given(users.findById(user.getId())).willReturn(Optional.of(user));

        service.delete(user.getId());

        then(users).should().delete(user);
    }

    @Test
    void deleteRejectsMissingUserWithoutDeleting() {
        var id = UUID.randomUUID();
        given(users.findById(id)).willReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.delete(id));

        then(users).should(never()).delete(any(User.class));
    }
}
