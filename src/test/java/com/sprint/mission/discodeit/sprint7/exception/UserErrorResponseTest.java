package com.sprint.mission.discodeit.sprint7.exception;

import com.sprint.mission.discodeit.controller.UserController;
import com.sprint.mission.discodeit.dto.UserCreateRequest;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

@SpringBootTest
@ActiveProfiles("test")
class UserErrorResponseTest {

	@Autowired
	private UserService users;

	@Autowired
	private UserController userController;

	@Test
	void missingUserUpdatesAndDeletesKeepNotFoundErrorContract() throws Exception {
		UUID userId = UUID.randomUUID();
		var mvc = standaloneSetup(userController).setControllerAdvice(new GlobalExceptionHandler()).build();
		for (var request : List.of(
				patch("/api/users/{userId}", userId).contentType(MediaType.APPLICATION_JSON).content("{}"),
				delete("/api/users/{userId}", userId))) {
			mvc.perform(request)
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
					.andExpect(jsonPath("$.message").value("사용자를 찾을 수 없습니다."))
					.andExpect(jsonPath("$.exceptionType").value("UserNotFoundException"))
					.andExpect(jsonPath("$.status").value(404))
					.andExpect(jsonPath("$.details.userId").value(userId.toString()))
					.andExpect(result -> {
						var exception = assertInstanceOf(UserNotFoundException.class, result.getResolvedException());
						assertEquals(Map.of("userId", userId), exception.getDetails());
					});
		}
	}

	@Test
	@Transactional
	void duplicateUserUpdatesReturnConflictWithFieldSpecificMessages() throws Exception {
		String existing = "existing-" + UUID.randomUUID();
		String target = "target-" + UUID.randomUUID();
		String existingEmail = existing + "@example.com";
		users.create(new UserCreateRequest(existing, existingEmail, "test-password", null));
		var user = users.create(new UserCreateRequest(target, target + "@example.com", "test-password", null));

		var duplicateUsername = assertThrows(UserAlreadyExistsException.class,
				() -> users.create(new UserCreateRequest(existing, target + "-new@example.com", "test-password", null)));
		assertEquals("이미 사용 중인 사용자 이름입니다.", duplicateUsername.getMessage());
		var duplicateEmail = assertThrows(UserAlreadyExistsException.class,
				() -> users.create(new UserCreateRequest(target + "-new", existingEmail, "test-password", null)));
		assertEquals("이미 사용 중인 이메일입니다.", duplicateEmail.getMessage());

		var mvc = standaloneSetup(userController).setControllerAdvice(new GlobalExceptionHandler()).build();
		for (String field : List.of("username", "email")) {
			String value = field.equals("username") ? existing : existingEmail;
			String message = field.equals("username") ? "이미 사용 중인 사용자 이름입니다." : "이미 사용 중인 이메일입니다.";
			mvc.perform(patch("/api/users/{userId}", user.id()).contentType(MediaType.APPLICATION_JSON)
						.content("{\"%s\":\"%s\"}".formatted(field, value)))
					.andExpect(status().isConflict())
					.andExpect(jsonPath("$.code").value("DUPLICATE_USER"))
					.andExpect(jsonPath("$.message").value(message))
					.andExpect(jsonPath("$.exceptionType").value("UserAlreadyExistsException"))
					.andExpect(jsonPath("$.status").value(409))
					.andExpect(jsonPath("$.details.field").value(field))
					.andExpect(jsonPath("$.traceId").isNotEmpty())
					.andExpect(result -> jsonPath("$.traceId")
							.value(result.getResponse().getHeader("X-Trace-Id")).match(result))
					.andExpect(result -> {
						var exception = assertInstanceOf(UserAlreadyExistsException.class, result.getResolvedException());
						assertEquals(Map.of("field", field), exception.getDetails());
					});
		}
	}
}
