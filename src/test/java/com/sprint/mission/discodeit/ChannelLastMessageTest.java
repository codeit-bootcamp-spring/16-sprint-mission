package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.dto.*;
import com.sprint.mission.discodeit.service.*;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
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
        var outsider = users.create(new UserCreateRequest(name + "-other", name + "-other@example.com", "password", null));
        entityManager.flush();
        entityManager.clear();
        assertEquals(user.id(), auth.login(new AuthLoginRequest(name, "password")).id());
        assertTrue(users.findById(user.id()).online());

        var channel = channels.createPrivate(new PrivateChannelCreateRequest(List.of(user.id(), user.id())));
        var publicChannel = channels.createPublic(new PublicChannelCreateRequest("public", "test"));
        assertEquals(List.of(user.id()), channels.findById(channel.id()).participantUserIds());
        assertEquals(1, reads.findAllByUserId(user.id()).size());
        assertThrows(IllegalArgumentException.class,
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
        assertNull(stored.get(1).attachments().get(0).bytes());
        assertEquals(user.id(), latest.participants().get(0).id());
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
        assertThrows(ResourceNotFoundException.class,
                () -> users.findById(user.id()));
        assertThrows(ResourceNotFoundException.class,
                () -> binaries.findMetadataById(updated.profileId()));
    }
}
