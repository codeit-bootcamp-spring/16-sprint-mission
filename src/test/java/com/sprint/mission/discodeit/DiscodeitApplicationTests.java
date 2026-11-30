package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.entity.Channel;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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

}
