package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.dto.*;
import com.sprint.mission.discodeit.service.*;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ChannelLastMessageTest {
    @Autowired UserService users;
    @Autowired AuthService auth;
    @Autowired ChannelService channels;
    @Autowired MessageService messages;
    @Autowired ReadStatusService reads;
    @Autowired BinaryContentService binaries;
    @Autowired UserStatusService statuses;
    @PersistenceContext EntityManager entityManager;

    @Test
    void postgresServicesKeepPrivacyAndComputeLatestTimeAfterReloadAndDeletion() throws Exception {
        String name = "jpa-" + UUID.randomUUID();
        var profile = new BinaryContentCreateRequest("avatar.png", "image/png", new byte[]{1});
        var user = users.create(new UserCreateRequest(name, name + "@example.com", "password", profile));
        var peer = users.create(new UserCreateRequest(name + "-peer", name + "-peer@example.com", "password", null));
        var outsider = users.create(new UserCreateRequest(name + "-other", name + "-other@example.com", "password", null));
        entityManager.flush();
        entityManager.clear();
        assertEquals(user.id(), auth.login(new AuthLoginRequest(name, "password")).id());
        assertTrue(users.findById(user.id()).online());

        var channel = channels.createPrivate(new PrivateChannelCreateRequest(List.of(user.id(), peer.id(), user.id())));
        var publicChannel = channels.createPublic(new PublicChannelCreateRequest("public", "test"));
        assertEquals(Set.of(user.id(), peer.id()), Set.copyOf(channels.findById(channel.id()).participantUserIds()));
        assertEquals(1, reads.findAllByUserId(user.id()).size());
        assertThrows(InvalidInputException.class,
                () -> messages.create(new MessageCreateRequest("denied", channel.id(), outsider.id(), List.of())));
        assertTrue(channels.findAllByUserId(outsider.id()).stream().noneMatch(item -> item.id().equals(channel.id())));

        var attachment = new BinaryContentCreateRequest("note.txt", "text/plain", new byte[]{2, 3});
        var first = messages.create(new MessageCreateRequest("first", channel.id(), user.id(), List.of(attachment)));
        var second = messages.create(new MessageCreateRequest("second", channel.id(), user.id(), List.of()));
        entityManager.clear();

        var latest = channels.findAllByUserId(user.id()).stream()
                .filter(item -> item.id().equals(channel.id())).findFirst().orElseThrow();
        var stored = messages.findAllByChannelId(channel.id(), 0).content();
        assertEquals(List.of(second.id(), first.id()), stored.stream().map(MessageDto::id).toList());
        assertEquals(stored.get(0).createdAt(), latest.lastMessageAt());
        UUID attachmentId = first.attachmentIds().get(0);
        assertEquals(List.of(attachmentId), stored.get(1).attachmentIds());
        assertEquals(user.id(), stored.get(0).author().id());
        assertEquals(user.profileId(), stored.get(0).author().profile().id());
        assertEquals("note.txt", stored.get(1).attachments().get(0).fileName());
        assertEquals("text/plain", stored.get(1).attachments().get(0).contentType());
        assertEquals(Set.of(user.id(), peer.id()), Set.copyOf(latest.participantUserIds()));
        assertEquals("note.txt", binaries.findAllMetadataByIdIn(List.of(attachmentId)).get(0).fileName());
        try (var stream = ((org.springframework.core.io.Resource) binaries.download(attachmentId).getBody()).getInputStream()) {
            assertArrayEquals(new byte[]{2, 3}, stream.readAllBytes());
        }

        assertEquals("edited", messages.update(new MessageUpdateRequest(first.id(), "edited")).content());
        messages.delete(second.id());
        assertEquals(stored.get(1).createdAt(), channels.findById(channel.id()).lastMessageAt());
        channels.delete(channel.id());
        entityManager.flush();
        entityManager.clear();
        assertTrue(reads.findAllByUserId(user.id()).isEmpty());
        assertNull(channels.findById(publicChannel.id()).lastMessageAt());
        assertThrows(ResourceNotFoundException.class,
                () -> binaries.findMetadataById(attachmentId));
    }

    @Test
    void privateChannelListDoesNotIssueMoreQueriesAsChannelCountGrows() {
        String name = "query-" + UUID.randomUUID();
        var user = users.create(new UserCreateRequest(name, name + "@example.com", "password", null));
        var peer = users.create(new UserCreateRequest(name + "-peer", name + "-peer@example.com", "password", null));
        var request = new PrivateChannelCreateRequest(List.of(user.id(), peer.id()));
        UUID first = channels.createPrivate(request).id();
        Statistics statistics = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        boolean originallyEnabled = statistics.isStatisticsEnabled();
        statistics.setStatisticsEnabled(true);
        try {
            long oneChannelQueries = countChannelListQueries(user.id(), List.of(first), statistics);

            UUID second = channels.createPrivate(request).id();
            UUID third = channels.createPrivate(request).id();
            long threeChannelQueries = countChannelListQueries(user.id(), List.of(first, second, third), statistics);

            assertEquals(oneChannelQueries, threeChannelQueries);
        } finally {
            statistics.setStatisticsEnabled(originallyEnabled);
        }
    }

    private long countChannelListQueries(UUID userId, List<UUID> expectedIds, Statistics statistics) {
        entityManager.flush();
        entityManager.clear();
        long before = statistics.getPrepareStatementCount();
        var visible = channels.findAllByUserId(userId);
        long count = statistics.getPrepareStatementCount() - before;

        var privateIds = visible.stream()
                .filter(channel -> channel.type() == ChannelType.PRIVATE)
                .map(ChannelDto::id)
                .collect(Collectors.toSet());
        assertEquals(Set.copyOf(expectedIds), privateIds);
        assertTrue(count > 0);
        return count;
    }

    @Test
    void cursorQueryCountStaysConstantForOneAndFiveMessages(TestReporter reporter) {
        UUID channelId = channels.createPublic(new PublicChannelCreateRequest("cursor queries", "test")).id();
        createMessageWithDistinctAuthorAndFiles(channelId);
        var cursor = new MessageCursor(Instant.now().plusSeconds(60), UUID.randomUUID());
        Statistics statistics = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        boolean originallyEnabled = statistics.isStatisticsEnabled();
        statistics.setStatisticsEnabled(true);
        try {
            long oneMessageQueries = countCursorQueries(channelId, cursor, 1, statistics);

            for (int i = 0; i < 4; i++) {
                createMessageWithDistinctAuthorAndFiles(channelId);
            }
            long fiveMessageQueries = countCursorQueries(channelId, cursor, 5, statistics);

            reporter.publishEntry("cursor SQL counts",
                    "1 message: %d, 5 messages: %d".formatted(oneMessageQueries, fiveMessageQueries));
            assertEquals(oneMessageQueries, fiveMessageQueries);
        } finally {
            statistics.setStatisticsEnabled(originallyEnabled);
        }
    }

    private void createMessageWithDistinctAuthorAndFiles(UUID channelId) {
        String username = "cursor-" + UUID.randomUUID();
        var profile = new BinaryContentCreateRequest("avatar.png", "image/png", new byte[]{1});
        var user = users.create(new UserCreateRequest(username, username + "@example.com", "password", profile));
        var attachment = new BinaryContentCreateRequest("note.txt", "text/plain", new byte[]{2});
        messages.create(new MessageCreateRequest("message", channelId, user.id(), List.of(attachment)));
    }

    private long countCursorQueries(UUID channelId, MessageCursor cursor, int expectedCount, Statistics statistics) {
        entityManager.flush();
        entityManager.clear();
        long before = statistics.getPrepareStatementCount();
        var content = messages.findAllByChannelId(channelId, cursor, 50).content();
        long queryCount = statistics.getPrepareStatementCount() - before;

        assertEquals(expectedCount, content.size());
        assertEquals(expectedCount, content.stream().map(message -> message.author().id()).distinct().count());
        assertEquals(expectedCount, content.stream().map(message -> message.author().profile().id()).distinct().count());
        assertEquals(expectedCount, content.stream().map(message -> message.attachments().get(0).id()).distinct().count());
        assertTrue(queryCount > 0);
        return queryCount;
    }

    @Test
    void userProfileAndStatusLifecycleUsesJpa() {
        String name = "jpa-" + UUID.randomUUID();
        var profile = new BinaryContentCreateRequest("old.png", "image/png", new byte[]{1});
        var user = users.create(new UserCreateRequest(name, name + "@example.com", "password", profile));
        var replacement = new BinaryContentCreateRequest("new.png", "image/png", new byte[]{2});
        var updated = users.update(new UserUpdateRequest(user.id(), null, null, null, replacement));
        assertNotEquals(user.profileId(), updated.profileId());
        assertThrows(ResourceNotFoundException.class,
                () -> binaries.findMetadataById(user.profileId()));

        UUID statusId = statuses.updateByUserId(user.id(), Instant.now()).id();
        entityManager.clear();
        statuses.delete(statusId);
        entityManager.flush();
        assertFalse(users.findById(user.id()).online());
        statuses.create(new UserStatusCreateRequest(user.id(), Instant.now()));
        assertTrue(users.findById(user.id()).online());

        users.delete(user.id());
        entityManager.flush();
        assertThrows(UserNotFoundException.class,
                () -> users.findById(user.id()));
        assertThrows(ResourceNotFoundException.class,
                () -> binaries.findMetadataById(updated.profileId()));
    }
}
