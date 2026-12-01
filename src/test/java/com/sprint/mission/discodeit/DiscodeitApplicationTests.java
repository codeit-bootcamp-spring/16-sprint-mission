package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest(properties = "discodeit.repository.file-directory=${java.io.tmpdir}/discodeit-context-test-${random.uuid}")
class DiscodeitApplicationTests {

	@PersistenceContext
	private EntityManager entityManager;

	@Test
	void contextLoads() {
	}

	@Test
	@Transactional
	void auditingSetsTimestampsWhenPersistingAndUpdating() {
		Channel channel = new Channel("audit test", "before update");
		// Clear the fallback values to verify that JPA supplies both timestamps.
		ReflectionTestUtils.setField(channel, "createdAt", null);
		ReflectionTestUtils.setField(channel, "updatedAt", null);
		entityManager.persist(channel);
		entityManager.flush();
		entityManager.refresh(channel);

		Instant createdAt = channel.getCreatedAt();
		assertNotNull(createdAt);
		assertEquals(createdAt, channel.getUpdatedAt());

		channel.update("audit test", "after update");
		ReflectionTestUtils.setField(channel, "updatedAt", null);
		entityManager.flush();
		entityManager.refresh(channel);

		assertEquals(createdAt, channel.getCreatedAt());
		assertNotNull(channel.getUpdatedAt());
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
		BinaryContent profile = new BinaryContent("avatar.png", "image/png", new byte[]{1});
		BinaryContent attachment = new BinaryContent("note.txt", "text/plain", new byte[]{2});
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

}
