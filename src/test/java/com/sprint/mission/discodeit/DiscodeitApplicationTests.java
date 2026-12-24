package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.controller.AuthController;
import com.sprint.mission.discodeit.controller.BinaryContentController;
import com.sprint.mission.discodeit.controller.MessageController;
import com.sprint.mission.discodeit.controller.ReadStatusController;
import com.sprint.mission.discodeit.controller.UserController;
import com.sprint.mission.discodeit.dto.AuthLoginRequest;
import com.sprint.mission.discodeit.dto.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.UserCreateRequest;
import com.sprint.mission.discodeit.dto.UserStatusCreateRequest;
import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.dto.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.exception.UserStatusAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.AuthService;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.ChannelService;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

@SpringBootTest
@ActiveProfiles("test")
class DiscodeitApplicationTests {

	@PersistenceContext
	private EntityManager entityManager;

	@Autowired
	private UserService users;

	@Autowired
	private ChannelService channels;

	@Autowired
	private UserStatusService userStatuses;

	@Autowired
	private ChannelRepository channelRepository;

	@Autowired
	private MessageService messages;

	@Autowired
	private ReadStatusController readStatusController;

	@Autowired
	private AuthController authController;

	@Autowired
	private AuthService auth;

	@Autowired
	private UserController userController;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private BinaryContentService binaryContents;

	@Autowired
	private BinaryContentController binaryContentController;

	@Value("${discodeit.storage.local.root-path}")
	private Path storageRoot;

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

	@Test
	void contextLoads() {
		String jdbcUrl = jdbc.execute((ConnectionCallback<String>) connection -> connection.getMetaData().getURL());
		assertNotNull(jdbcUrl);
		assertTrue(jdbcUrl.startsWith("jdbc:h2:mem:"));
	}

	@Test
	@Transactional
	void loginReturnsUserProfileAndOnlineStatus() throws Exception {
		String username = "login-" + UUID.randomUUID();
		var profile = new BinaryContentCreateRequest("avatar.png", "image/png", new byte[]{1, 2});
		var user = users.create(new UserCreateRequest(username, username + "@example.com", "test-password", profile));
		entityManager.flush();
		entityManager.clear();

		standaloneSetup(authController).build().perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"%s","password":"test-password"}
								""".formatted(username)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(user.id().toString()))
				.andExpect(jsonPath("$.username").value(username))
				.andExpect(jsonPath("$.email").value(username + "@example.com"))
				.andExpect(jsonPath("$.profile.id").value(user.profile().id().toString()))
				.andExpect(jsonPath("$.profile.fileName").value("avatar.png"))
				.andExpect(jsonPath("$.online").value(true))
				.andExpect(jsonPath("$.password").doesNotHaveJsonPath());
	}

	@Test
	@Transactional
	void storesOnlyHashesForNewAndChangedPasswords() {
		String username = "hash-" + UUID.randomUUID();
		String original = "가".repeat(40);
		var user = users.create(new UserCreateRequest(username, username + "@example.com", original, null));
		String firstHash = jdbc.queryForObject("select password from users where id = ?", String.class, user.id());
		assertTrue(firstHash.startsWith("{pbkdf2@SpringSecurity_v5_8}"));
		assertEquals(user.id(), auth.login(new AuthLoginRequest(username, original)).id());

		users.update(new UserUpdateRequest(user.id(), null, "updated-" + username + "@example.com", null, null));
		assertEquals(firstHash, jdbc.queryForObject("select password from users where id = ?", String.class, user.id()));
		users.update(new UserUpdateRequest(user.id(), null, null, "new-password", null));
		assertThrows(InvalidInputException.class, () -> auth.login(new AuthLoginRequest(username, original)));
		assertEquals(user.id(), auth.login(new AuthLoginRequest(username, "new-password")).id());
	}

	@ParameterizedTest
	@ValueSource(ints = {15, 75})
	@Transactional
	void upgradesLegacyPasswordOnSuccessfulLogin(int length) {
		String username = "legacy-" + UUID.randomUUID();
		String legacyPassword = "가".repeat(length);
		var user = new User(username, username + "@example.com", legacyPassword);
		new UserStatus(user, Instant.now());
		entityManager.persist(user);
		entityManager.flush();
		entityManager.clear();

		assertEquals(user.getId(), auth.login(new AuthLoginRequest(username, legacyPassword)).id());
		String stored = jdbc.queryForObject("select password from users where id = ?", String.class, user.getId());
		assertTrue(stored.startsWith("{pbkdf2@SpringSecurity_v5_8}"));
		entityManager.clear();
		assertEquals(user.getId(), auth.login(new AuthLoginRequest(username, legacyPassword)).id());
	}

	@Test
	@Transactional
	void unregisteredPasswordEncoderReturnsExistingLoginFailure() throws Exception {
		String username = "unknown-" + UUID.randomUUID();
		String storedPassword = "{unregistered}fixture";
		var user = new User(username, username + "@example.com", storedPassword);
		new UserStatus(user, Instant.now());
		entityManager.persist(user);
		entityManager.flush();
		entityManager.clear();

		standaloneSetup(authController)
				.setControllerAdvice(new GlobalExceptionHandler()).build()
				.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"%s","password":"%s"}
								""".formatted(username, storedPassword)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_INPUT"))
				.andExpect(jsonPath("$.message").value("Wrong password"));

		assertEquals(storedPassword,
				jdbc.queryForObject("select password from users where id = ?", String.class, user.getId()));
	}

	@Test
	@Transactional
	void channelDetailReturnsTheLatestMessageTimestampOrNull() {
		var channel = channels.createPublic(new PublicChannelCreateRequest("channel with messages", null));
		var emptyChannel = channels.createPublic(new PublicChannelCreateRequest("empty channel", null));
		OffsetDateTime latest = OffsetDateTime.parse("2026-01-02T12:00:00Z");
		entityManager.flush();

		String insertMessage = "insert into messages (id, created_at, content, channel_id) values (?, ?, ?, ?)";
		jdbc.update(insertMessage, UUID.randomUUID(), latest, "latest", channel.id());
		jdbc.update(insertMessage, UUID.randomUUID(), latest.minusSeconds(1), "older", channel.id());
		entityManager.clear();

		assertEquals(latest.toInstant(), channels.findById(channel.id()).lastMessageAt());
		assertNull(channels.findById(emptyChannel.id()).lastMessageAt());
	}

	@Test
	@Transactional
	void auditingSetsTimestampsWhenPersistingAndUpdating() {
		Channel channel = new Channel("audit test", "before update");
		assertNotNull(channel.getId());
		assertTrue(channel.isNew());
		assertNull(channel.getCreatedAt());
		assertNull(channel.getUpdatedAt());

		assertSame(channel, channelRepository.saveAndFlush(channel));
		assertFalse(channel.isNew());
		entityManager.clear();
		channel = channelRepository.findById(channel.getId()).orElseThrow();
		assertFalse(channel.isNew());

		Instant createdAt = channel.getCreatedAt();
		assertNotNull(createdAt);
		assertEquals(createdAt, channel.getUpdatedAt());

		Instant previousUpdatedAt = channel.getUpdatedAt();
		channel.update("audit test", "after update");
		assertEquals(previousUpdatedAt, channel.getUpdatedAt());
		entityManager.flush();
		entityManager.refresh(channel);

		assertEquals(createdAt, channel.getCreatedAt());
		assertTrue(channel.getUpdatedAt().isAfter(previousUpdatedAt));
	}

	@Test
	@Transactional
	void userPersistsItsStatusAndRemovingTheLinkDeletesTheOrphan() {
		String username = "orphan-" + UUID.randomUUID();
		User user = new User(username, username + "@example.com", "test-password");
		UserStatus status = new UserStatus(user, Instant.now());

		entityManager.persist(user);
		entityManager.flush();
		entityManager.clear();

		User storedUser = entityManager.find(User.class, user.getId());
		UserStatus storedStatus = storedUser.getStatus();
		assertEquals(status.getId(), storedStatus.getId());

		storedUser.removeStatus(storedStatus);
		entityManager.flush();
		entityManager.clear();

		assertNotNull(entityManager.find(User.class, user.getId()));
		assertNull(entityManager.find(UserStatus.class, status.getId()));
	}

	@Test
	@Transactional
	void deletesFollowTheDatabaseForeignKeysAndKeepAttachmentFiles() {
		String username = "delete-" + UUID.randomUUID();
		BinaryContent profile = new BinaryContent("avatar.png", "image/png", 1);
		BinaryContent attachment = new BinaryContent("note.txt", "text/plain", 1);
		User user = new User(username, username + "@example.com", "test-password", profile);
		UserStatus status = new UserStatus(user, Instant.now());
		Channel channel = new Channel("delete test", "test");
		Message message = new Message("test", user, channel, List.of(attachment));
		ReadStatus readStatus = new ReadStatus(user, channel, Instant.now());
		entityManager.persist(profile);
		entityManager.persist(attachment);
		entityManager.persist(user);
		entityManager.persist(channel);
		entityManager.persist(message);
		entityManager.persist(readStatus);
		entityManager.flush();
		entityManager.clear();

		entityManager.remove(entityManager.find(BinaryContent.class, profile.getId()));
		entityManager.flush();
		entityManager.clear();
		User storedUser = entityManager.find(User.class, user.getId());
		assertNull(storedUser.getProfile());

		entityManager.remove(storedUser);
		entityManager.flush();
		entityManager.clear();
		assertNull(entityManager.find(UserStatus.class, status.getId()));
		assertNull(entityManager.find(ReadStatus.class, readStatus.getId()));
		Message remainingMessage = entityManager.find(Message.class, message.getId());
		assertNotNull(remainingMessage);
		assertNull(remainingMessage.getAuthor());
		assertEquals(List.of(attachment.getId()), remainingMessage.getAttachmentIds());

		entityManager.clear();
		entityManager.remove(entityManager.find(Channel.class, channel.getId()));
		entityManager.flush();
		entityManager.clear();
		assertNull(entityManager.find(Message.class, message.getId()));
		assertNotNull(entityManager.find(BinaryContent.class, attachment.getId()));
	}

	@Test
	@Transactional
	void userStatusCreateAndReadReturnDtos() {
		String username = "status-dto-" + UUID.randomUUID();
		User user = new User(username, username + "@example.com", "test-password");
		entityManager.persist(user);
		entityManager.flush();

		Instant lastActiveAt = Instant.parse("2025-01-03T00:00:00Z");
		UserStatusDto created = userStatuses.create(new UserStatusCreateRequest(user.getId(), lastActiveAt));
		entityManager.clear();

		assertEquals(user.getId(), created.userId());
		assertEquals(lastActiveAt, created.lastActiveAt());
		assertNotNull(created.createdAt());
		assertFalse(created.online());

		UserStatusDto found = userStatuses.findById(created.id());
		assertEquals(created.userId(), found.userId());
		assertEquals(created.lastActiveAt(), found.lastActiveAt());
		assertEquals(found, userStatuses.findAll().stream()
				.filter(item -> created.id().equals(item.id()))
				.findFirst().orElseThrow());
	}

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

	@Test
	void userStatusPatchReturnsBadRequestOrNotFound() throws Exception {
		var mvc = standaloneSetup(userController)
				.setControllerAdvice(new GlobalExceptionHandler()).build();
		UUID missingUserId = UUID.randomUUID();
		mvc.perform(patch("/api/users/{id}/userStatus", missingUserId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
		mvc.perform(patch("/api/users/{id}/userStatus", missingUserId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"newLastActiveAt\":\"2025-01-03T00:00:00Z\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
	}

	@Test
	void statusEndpointsReturnDtosAfterServiceTransactionsClose() throws Exception {
		String username = "status-" + UUID.randomUUID();
		var user = users.create(new UserCreateRequest(username, username + "@example.com", "test-password", null));
		UUID channelId = null;
		try {
			channelId = channels.createPublic(new PublicChannelCreateRequest("status test", "test")).id();
			var mvc = standaloneSetup(readStatusController, userController).build();
			var created = mvc.perform(post("/api/readStatuses")
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"userId":"%s","channelId":"%s","lastReadAt":"2025-01-01T00:00:00Z"}
							""".formatted(user.id(), channelId)))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.channelId").value(channelId.toString()))
					.andReturn();

			String location = created.getResponse().getHeader("Location");
			assertNotNull(location);
			mvc.perform(patch(java.net.URI.create(location))
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"newLastReadAt\":\"2025-01-02T00:00:00Z\"}"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.lastReadAt").value("2025-01-02T00:00:00Z"));
			mvc.perform(get("/api/readStatuses").param("userId", user.id().toString()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$[0].userId").value(user.id().toString()))
					.andExpect(jsonPath("$[0].lastReadAt").value("2025-01-02T00:00:00Z"));
			mvc.perform(patch("/api/users/{id}/userStatus", user.id())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"newLastActiveAt\":\"2025-01-03T00:00:00Z\"}"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.userId").value(user.id().toString()));
		} finally {
			if (channelId != null) {
				channels.delete(channelId);
			}
			users.delete(user.id());
		}
	}

	@Test
	void attachmentWriteFailureRollsBackTheWholeMessageCreation() {
		String username = "rollback-" + UUID.randomUUID();
		var user = users.create(new UserCreateRequest(username, username + "@example.com", "test-password", null));
		UUID channelId = null;
		try {
			UUID savedChannelId = channels.createPublic(new PublicChannelCreateRequest("rollback test", "test")).id();
			channelId = savedChannelId;
			String validName = UUID.randomUUID() + ".txt";
			var validFile = new BinaryContentCreateRequest(validName, "text/plain", new byte[]{1});
			var invalidFile = new BinaryContentCreateRequest("x".repeat(256), "text/plain", new byte[]{2});

			assertThrows(DataIntegrityViolationException.class, () -> messages.create(
					new MessageCreateRequest("test", savedChannelId, user.id(), List.of(validFile, invalidFile))));
			assertTrue(messages.findAllByChannelId(savedChannelId, 0).content().isEmpty());
			assertEquals(0, jdbc.queryForObject(
					"select count(*) from binary_contents where file_name = ?", Integer.class, validName));
		} finally {
			if (channelId != null) {
				channels.delete(channelId);
			}
			users.delete(user.id());
		}
	}

	@Test
	void binaryContentStoresMetadataInPostgresAndRemovesFileAfterCommit() throws Exception {
		byte[] bytes = {1, 2, 3};
		var metadata = binaryContents.create(new BinaryContentCreateRequest("file.txt", "text/plain", bytes));
		Path path = storageRoot.resolve(metadata.getId().toString());
		try {
			assertEquals(bytes.length, binaryContents.findMetadataById(metadata.getId()).size());
			assertTrue(Files.isRegularFile(path));
			Resource resource = (Resource) binaryContents.download(metadata.getId()).getBody();
			assertNotNull(resource);
			try (var stream = resource.getInputStream()) {
				assertArrayEquals(bytes, stream.readAllBytes());
			}
		} finally {
			binaryContents.delete(metadata.getId());
		}
		assertFalse(Files.exists(path));
	}

	@Test
	void downloadReturns404WhenMetadataExistsButFileIsMissing() throws Exception {
		var content = binaryContents.create(new BinaryContentCreateRequest("missing.txt", "text/plain", new byte[]{1}));
		try {
			Files.delete(storageRoot.resolve(content.getId().toString()));
			assertEquals(content.getId(), binaryContents.findMetadataById(content.getId()).id());

			standaloneSetup(binaryContentController)
					.setControllerAdvice(new com.sprint.mission.discodeit.exception.GlobalExceptionHandler())
					.build().perform(get("/api/binaryContents/{id}/download", content.getId()))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
		} finally {
			binaryContents.delete(content.getId());
		}
	}

	@Test
	@Transactional
	void messagePagesSupportV12CursorAndLegacyOffset() throws Exception {
		UUID channelId = channels.createPublic(new PublicChannelCreateRequest("pagination", "test")).id();
		entityManager.flush();
		var baseTime = OffsetDateTime.parse("2025-01-01T00:00:00Z");
		UUID[] ids = new UUID[52];
		for (int i = 0; i < ids.length; i++) {
			ids[i] = UUID.randomUUID();
			jdbc.update("insert into messages (id, created_at, content, channel_id) values (?, ?, ?, ?)",
					ids[i], baseTime.plusSeconds(i), "message " + i, channelId);
		}
		jdbc.update("update messages set created_at = ? where id = ?", baseTime.plusSeconds(51), ids[50]);
		String newestId = java.util.stream.Stream.of(ids[50], ids[51]).map(UUID::toString)
				.max(String::compareTo).orElseThrow();
		var mvc = standaloneSetup(new MessageController(messages))
				.setControllerAdvice(new com.sprint.mission.discodeit.exception.GlobalExceptionHandler()).build();

		String missingChannelId = UUID.randomUUID().toString();
		mvc.perform(get("/api/messages").param("channelId", missingChannelId))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
		mvc.perform(get("/api/messages").param("channelId", missingChannelId).param("page", "0"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));

		mvc.perform(get("/api/messages").param("channelId", channelId.toString()).param("page", "0"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(50)))
				.andExpect(jsonPath("$.number").value(0))
				.andExpect(jsonPath("$.content[0].id").value(newestId))
				.andExpect(jsonPath("$.content[49].id").value(ids[2].toString()))
				.andExpect(jsonPath("$.hasNext").value(true))
				.andExpect(jsonPath("$.totalElements").value(nullValue()));
		mvc.perform(get("/api/messages").param("channelId", channelId.toString()).param("page", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].id").value(ids[1].toString()))
				.andExpect(jsonPath("$.hasNext").value(false));
		mvc.perform(get("/api/messages").param("channelId", channelId.toString()).param("page", "-1"))
				.andExpect(status().isBadRequest());
		mvc.perform(get("/api/messages").param("channelId", channelId.toString()).param("size", "3"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(3)))
				.andExpect(jsonPath("$.size").value(3))
				.andExpect(jsonPath("$.nextCursor.id").value(ids[49].toString()));

		mvc.perform(get("/api/messages").param("channelId", channelId.toString())
						.param("cursor", baseTime.plusSeconds(2).toString()).param("size", "50"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].id").value(ids[1].toString()))
				.andExpect(jsonPath("$.nextCursor").value(nullValue()));

		// Put a timestamp tie exactly across the cursor boundary.
		jdbc.update("update messages set created_at = ? where id = ?", baseTime.plusSeconds(2), ids[1]);
		entityManager.clear();
		String boundaryId = java.util.stream.Stream.of(ids[1], ids[2]).map(UUID::toString)
				.max(String::compareTo).orElseThrow();
		String nextId = boundaryId.equals(ids[1].toString()) ? ids[2].toString() : ids[1].toString();
		var cursorRequest = get("/api/messages").param("channelId", channelId.toString());
		mvc.perform(cursorRequest)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(50)))
				.andExpect(jsonPath("$.nextCursor.id").value(boundaryId))
				.andExpect(jsonPath("$.hasNext").value(true))
				.andExpect(jsonPath("$.number").doesNotHaveJsonPath());

		jdbc.update("insert into messages (id, created_at, content, channel_id) values (?, ?, ?, ?)",
				UUID.randomUUID(), baseTime.plusSeconds(60), "new message", channelId);
		mvc.perform(get("/api/messages").param("channelId", channelId.toString())
						.param("cursor", baseTime.plusSeconds(2).toString()).param("cursorId", boundaryId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].id").value(nextId))
				.andExpect(jsonPath("$.content[1].id").value(ids[0].toString()))
				.andExpect(jsonPath("$.nextCursor").value(nullValue()))
				.andExpect(jsonPath("$.hasNext").value(false));

		mvc.perform(get("/api/messages").param("channelId", channelId.toString())
						.param("cursor[createdAt]", baseTime.plusSeconds(2).toString())
						.param("cursor[id]", boundaryId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].id").value(nextId))
				.andExpect(jsonPath("$.content[1].id").value(ids[0].toString()))
				.andExpect(jsonPath("$.nextCursor").value(nullValue()))
				.andExpect(jsonPath("$.hasNext").value(false));

		mvc.perform(get("/api/messages").param("channelId", channelId.toString())
						.param("cursor", baseTime.plusSeconds(3).toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(3)))
				.andExpect(jsonPath("$.content[0].id").value(boundaryId))
				.andExpect(jsonPath("$.content[1].id").value(nextId))
				.andExpect(jsonPath("$.content[2].id").value(ids[0].toString()))
				.andExpect(jsonPath("$.hasNext").value(false));
		mvc.perform(get("/api/messages").param("channelId", channelId.toString()).param("size", "51"))
				.andExpect(status().isBadRequest());

		jdbc.update("update messages set created_at = ? where channel_id = ?", baseTime, channelId);
		entityManager.clear();
		var orderedIds = jdbc.queryForList(
				"select id from messages where channel_id = ? order by created_at desc, id desc", UUID.class, channelId)
				.stream().map(UUID::toString).toList();
		assertEquals(53, orderedIds.size());
		String nextCursorId = orderedIds.get(49);
		mvc.perform(get("/api/messages").param("channelId", channelId.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].id").value(org.hamcrest.Matchers.contains(orderedIds.subList(0, 50).toArray(String[]::new))))
				.andExpect(jsonPath("$.nextCursor.id").value(nextCursorId))
				.andExpect(jsonPath("$.hasNext").value(true));

		mvc.perform(get("/api/messages").param("channelId", channelId.toString())
						.param("cursor[createdAt]", baseTime.toInstant().toString()).param("cursor[id]", nextCursorId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[*].id").value(org.hamcrest.Matchers.contains(orderedIds.subList(50, 53).toArray(String[]::new))))
				.andExpect(jsonPath("$.hasNext").value(false))
				.andExpect(jsonPath("$.nextCursor").value(nullValue()));

		mvc.perform(get("/api/messages").param("channelId", channelId.toString())
						.param("cursor", baseTime.toInstant().toString()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(
						"같은 작성 시각의 메시지가 여러 건입니다. 다음 페이지를 조회하려면 cursorId를 함께 보내주세요."));

		mvc.perform(get("/api/messages").param("channelId", channelId.toString())
						.param("cursorId", boundaryId))
				.andExpect(status().isBadRequest());
		mvc.perform(get("/api/messages").param("channelId", channelId.toString())
						.param("cursor[id]", boundaryId))
				.andExpect(status().isBadRequest());
		mvc.perform(get("/api/messages").param("channelId", channelId.toString())
						.param("cursor", baseTime.plusSeconds(2).toString())
						.param("cursor[id]", boundaryId))
				.andExpect(status().isBadRequest());
	}

}
