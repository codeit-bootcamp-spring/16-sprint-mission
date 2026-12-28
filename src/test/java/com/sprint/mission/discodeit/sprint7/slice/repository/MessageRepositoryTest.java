package com.sprint.mission.discodeit.sprint7.slice.repository;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.MessageRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(showSql = false, properties = "spring.datasource.name=discodeit_repository")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@EnableJpaAuditing
class MessageRepositoryTest {

    @Autowired
    private MessageRepository messages;

    @Autowired
    private EntityManager entityManager;

    private static final Instant BASE_TIME = Instant.parse("2025-01-01T10:00:00Z");
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    @Autowired
    private JdbcTemplate jdbc;

    private final User author = new User("Alice", "alice@example.com", "test-password");
    private final Channel channel = new Channel("general", "description");
    private final Channel other = new Channel("other", "description");

    @BeforeEach
    void saveAuthorAndChannels() {
        entityManager.persist(author);
        entityManager.persist(channel);
        entityManager.persist(other);
    }

    // Fix timestamps so ordering does not depend on clock precision or execution speed.
    private Message saveAt(Channel target, String content, int seconds) {
        var message = messages.saveAndFlush(new Message(content, author, target));
        jdbc.update("update messages set created_at = ? where id = ?",
                BASE_TIME.plusSeconds(seconds), message.getId());
        entityManager.refresh(message);
        return message;
    }

    @Test
    void firstPageIsNewestFirstAndExcludesOtherChannels() {
        saveAt(channel, "old", 0);
        saveAt(channel, "new", 2);
        saveAt(channel, "middle", 1);
        saveAt(other, "unrelated", 3);

        var page = messages.findByChannel_Id(channel.getId(), PageRequest.of(0, 2, NEWEST_FIRST));

        assertEquals(List.of("new", "middle"), page.stream().map(Message::getContent).toList());
        assertTrue(page.hasNext());
    }

    @Test
    void lastPageHasNoNextPageAndOutOfRangePageIsEmpty() {
        saveAt(channel, "first", 0);
        saveAt(channel, "second", 1);
        saveAt(channel, "third", 2);

        var last = messages.findByChannel_Id(channel.getId(), PageRequest.of(1, 2, NEWEST_FIRST));
        var empty = messages.findByChannel_Id(channel.getId(), PageRequest.of(2, 2, NEWEST_FIRST));

        assertEquals(List.of("first"), last.stream().map(Message::getContent).toList());
        assertFalse(last.hasNext());
        assertTrue(empty.isEmpty());
        assertFalse(empty.hasNext());
    }

    @Test
    void cursorUsesIdToSeparateMessagesWithIdenticalTimestamps() {
        var oldest = saveAt(channel, "old", 0);
        saveAt(channel, "same time A", 1);
        saveAt(channel, "same time B", 1);
        saveAt(other, "unrelated", 0);
        var first = messages.findByChannel_Id(channel.getId(), PageRequest.of(0, 3, NEWEST_FIRST));
        var cursor = first.getContent().get(0);
        var next = first.getContent().get(1);
        assertEquals(cursor.getCreatedAt(), next.getCreatedAt());

        var result = messages.findBeforeCursor(channel.getId(), cursor.getCreatedAt(),
                cursor.getId(), PageRequest.of(0, 2));

        assertEquals(List.of(next.getId(), oldest.getId()), result.stream().map(Message::getId).toList());
        assertFalse(result.hasNext());
    }

    @Test
    void cursorAtOldestMessageReturnsEmptySlice() {
        var oldest = saveAt(channel, "old", 0);
        saveAt(channel, "new", 1);

        var result = messages.findBeforeCursor(channel.getId(), oldest.getCreatedAt(),
                oldest.getId(), PageRequest.of(0, 2));

        assertTrue(result.isEmpty());
        assertFalse(result.hasNext());
    }

    @Test
    void latestTimesAreGroupedByChannel() {
        saveAt(channel, "new", 2);
        saveAt(channel, "old", 0);
        saveAt(other, "other", 1);

        var latest = messages.findLatestByChannelIds(List.of(channel.getId(), other.getId())).stream()
                .collect(Collectors.toMap(MessageRepository.LatestMessage::getChannelId,
                        MessageRepository.LatestMessage::getCreatedAt));

        assertEquals(Map.of(channel.getId(), BASE_TIME.plusSeconds(2),
                other.getId(), BASE_TIME.plusSeconds(1)), latest);
    }

    @Test
    void latestTimesExcludeChannelsWithNoMessages() {
        saveAt(other, "unrelated", 0);
        assertTrue(messages.findLatestByChannelIds(List.of(channel.getId())).isEmpty());
    }

    @Test
    void attachmentQueryReturnsOnlyRequestedMessageLinks() {
        var file = new BinaryContent("note.txt", "text/plain", 3);
        var unrelated = new BinaryContent("other.txt", "text/plain", 5);
        entityManager.persist(file);
        entityManager.persist(unrelated);
        var target = messages.saveAndFlush(new Message("hello", author, channel, List.of(file)));
        messages.saveAndFlush(new Message("other", author, channel, List.of(unrelated)));
        entityManager.clear();

        var links = messages.findAttachmentIds(List.of(target.getId()));

        assertEquals(1, links.size());
        assertEquals(target.getId(), links.get(0).getMessageId());
        assertEquals(file.getId(), links.get(0).getAttachmentId());
    }

    @Test
    void attachmentQueryReturnsEmptyForTextOnlyMessage() {
        var text = messages.saveAndFlush(new Message("text", author, channel));
        assertTrue(messages.findAttachmentIds(List.of(text.getId())).isEmpty());
    }

    @Test
    void chronologicalQueryReturnsOnlyTargetChannelInAscendingOrder() {
        saveAt(channel, "new", 2);
        saveAt(channel, "old", 0);
        saveAt(other, "unrelated", 1);

        var result = messages.findAllByChannel_IdOrderByCreatedAtAsc(channel.getId());

        assertEquals(List.of("old", "new"), result.stream().map(Message::getContent).toList());
    }

    @Test
    void chronologicalQueryReturnsEmptyForChannelWithoutMessages() {
        saveAt(other, "unrelated", 1);
        assertTrue(messages.findAllByChannel_IdOrderByCreatedAtAsc(channel.getId()).isEmpty());
    }
}
