package com.sprint.mission.discodeit.sprint7.exception;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.dto.UserCreateRequest;
import com.sprint.mission.discodeit.dto.UserStatusCreateRequest;
import com.sprint.mission.discodeit.dto.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.exception.UserStatusAlreadyExistsException;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class UserStatusErrorTest {

	@Autowired
	private UserService users;

	@Autowired
	private UserStatusService userStatuses;

	@Test
	@Transactional
	void userStatusServiceDistinguishesInvalidMissingAndDuplicateRequests() {
		String username = "status-errors-" + UUID.randomUUID();
		var user = users.create(new UserCreateRequest(username, username + "@example.com", "test-password", null));
		UUID missingId = UUID.randomUUID();
		Instant lastActiveAt = Instant.parse("2025-01-03T00:00:00Z");

		assertThrows(InvalidInputException.class,
				() -> userStatuses.create(new UserStatusCreateRequest(user.id(), null)));
		assertThrows(ResourceNotFoundException.class,
				() -> userStatuses.create(new UserStatusCreateRequest(missingId, lastActiveAt)));
		assertThrows(ResourceNotFoundException.class, () -> userStatuses.findById(missingId));
		assertThrows(ResourceNotFoundException.class,
				() -> userStatuses.update(new UserStatusUpdateRequest(missingId, lastActiveAt)));
		assertThrows(ResourceNotFoundException.class, () -> userStatuses.delete(missingId));

		var duplicate = assertThrows(UserStatusAlreadyExistsException.class,
				() -> userStatuses.create(new UserStatusCreateRequest(user.id(), lastActiveAt)));
		var response = new GlobalExceptionHandler().handleDiscodeitException(duplicate);
		assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
		assertEquals("USER_STATUS_ALREADY_EXISTS", response.getBody().code());
		assertEquals(duplicate.getMessage(), response.getBody().message());
		assertEquals(response.getBody().traceId(), response.getHeaders().getFirst("X-Trace-Id"));
	}
}
