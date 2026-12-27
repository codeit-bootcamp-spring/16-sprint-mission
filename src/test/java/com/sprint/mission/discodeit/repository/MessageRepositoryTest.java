package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing(modifyOnCreate = false)
class MessageRepositoryTest {

    private static final Instant BASE_TIME = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private TestEntityManager entityManager;

    private User author;
    private Channel channel;
    private Channel otherChannel;

    @BeforeEach
    void setUp() {
        author = new User();
        author.setUsername("user1");
        author.setEmail("user1@example.com");
        author.setPassword("password1!");
        entityManager.persist(author);
        channel = saveChannel();
        otherChannel = saveChannel();
    }

    @Test
    @DisplayName("해당 채널의 메시지를 최신순으로 페이지 크기만큼 조회")
    void find_all_desc_success_test() {
        // given
        saveMessage(channel, "두 번째", 2);
        saveMessage(channel, "세 번째", 3);
        saveMessage(channel, "첫 번째", 1);
        saveMessage(otherChannel, "다른 채널", 4);

        // when
        Slice<Message> firstPage = messageRepository
                .findAllByChannelIdOrderByCreatedAtDesc(channel.getId(), PageRequest.of(0, 2));
        Slice<Message> secondPage = messageRepository
                .findAllByChannelIdOrderByCreatedAtDesc(channel.getId(), PageRequest.of(1, 2));

        // then
        assertEquals(List.of("세 번째", "두 번째"), contents(firstPage.getContent()));
        assertTrue(firstPage.hasNext());
        assertEquals(List.of("첫 번째"), contents(secondPage.getContent()));
        assertFalse(secondPage.hasNext());
    }

    @Test
    @DisplayName("해당 채널에 메시지가 없을 경우 최신순 조회 시 빈 결과 반환")
    void find_all_desc_empty_test() {
        // given
        saveMessage(otherChannel, "다른 채널", 1);

        // when
        Slice<Message> result = messageRepository
                .findAllByChannelIdOrderByCreatedAtDesc(channel.getId(), PageRequest.of(0, 2));

        // then
        assertTrue(result.isEmpty());
        assertFalse(result.hasNext());
    }

    @Test
    @DisplayName("커서보다 먼저 작성된 메시지를 최신순으로 페이지 크기만큼 조회")
    void find_all_by_cursor_success_test() {
        // given
        saveMessage(channel, "첫 번째", 1);
        saveMessage(channel, "두 번째", 2);
        saveMessage(channel, "세 번째", 3);
        saveMessage(channel, "네 번째", 4);
        saveMessage(otherChannel, "다른 채널", 1);
        Pageable pageable = PageRequest.of(0, 2);

        // when
        Slice<Message> fromFourth = messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                channel.getId(), at(4), pageable);
        Slice<Message> fromSecond = messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                channel.getId(), at(2), pageable);

        // then
        assertEquals(List.of("세 번째", "두 번째"), contents(fromFourth.getContent()));
        assertTrue(fromFourth.hasNext());
        assertEquals(List.of("첫 번째"), contents(fromSecond.getContent()));
        assertFalse(fromSecond.hasNext());
    }

    @Test
    @DisplayName("커서보다 먼저 작성된 메시지가 없을 경우 빈 결과 반환")
    void find_all_by_cursor_empty_test() {
        // given
        saveMessage(channel, "첫 번째", 1);
        saveMessage(channel, "두 번째", 2);

        // when
        Slice<Message> result = messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                channel.getId(), at(1), PageRequest.of(0, 2));

        // then
        assertTrue(result.isEmpty());
        assertFalse(result.hasNext());
    }

    @Test
    @DisplayName("해당 채널의 모든 메시지를 오래된 순으로 조회")
    void find_all_asc_success_test() {
        // given
        saveMessage(channel, "두 번째", 2);
        saveMessage(channel, "세 번째", 3);
        saveMessage(channel, "첫 번째", 1);
        saveMessage(otherChannel, "다른 채널", 1);

        // when
        List<Message> result = messageRepository.findAllByChannelIdOrderByCreatedAtAsc(channel.getId());

        // then
        assertEquals(List.of("첫 번째", "두 번째", "세 번째"), contents(result));
    }

    @Test
    @DisplayName("해당 채널에 메시지가 없을 경우 오래된 순 조회 시 빈 목록 반환")
    void find_all_asc_empty_test() {
        // given
        saveMessage(otherChannel, "다른 채널", 1);

        // when, then
        assertTrue(messageRepository.findAllByChannelIdOrderByCreatedAtAsc(channel.getId()).isEmpty());
    }

    @Test
    @DisplayName("요청한 채널별로 마지막 메시지 시각 조회")
    void find_last_message_at_success_test() {
        // given
        Channel notRequested = saveChannel();
        saveMessage(channel, "첫 번째", 1);
        saveMessage(channel, "세 번째", 3);
        saveMessage(channel, "두 번째", 2);
        saveMessage(otherChannel, "다른 채널", 5);
        saveMessage(notRequested, "요청하지 않은 채널", 9);

        // when
        Map<UUID, Instant> result = findLastMessageAt(List.of(channel.getId(), otherChannel.getId()));

        // then
        assertEquals(Map.of(channel.getId(), at(3), otherChannel.getId(), at(5)), result);
    }

    @Test
    @DisplayName("메시지가 없는 채널은 마지막 메시지 시각 결과에 포함되지 않음")
    void find_last_message_at_without_message_test() {
        // given
        saveMessage(channel, "첫 번째", 1);

        // when
        Map<UUID, Instant> result = findLastMessageAt(List.of(channel.getId(), otherChannel.getId()));

        // then
        assertEquals(Map.of(channel.getId(), at(1)), result);
    }

    private Channel saveChannel() {
        Channel saved = new Channel();
        saved.setType(ChannelType.PUBLIC);
        return entityManager.persist(saved);
    }

    private void saveMessage(Channel target, String content, long seconds) {
        Message message = new Message();
        message.setContent(content);
        message.setChannel(target);
        message.setAuthor(author);
        entityManager.persistAndFlush(message);
        // 저장할 때 Auditing이 createdAt을 현재 시각으로 채우므로, 순서를 고정하려면 저장한 뒤 SQL로 바꿔야 한다
        entityManager.getEntityManager()
                .createNativeQuery("UPDATE messages SET created_at = :createdAt WHERE id = :id")
                .setParameter("createdAt", at(seconds))
                .setParameter("id", message.getId())
                .executeUpdate();
        entityManager.clear();
    }

    private Instant at(long seconds) {
        return BASE_TIME.plusSeconds(seconds);
    }

    private List<String> contents(List<Message> messages) {
        return messages.stream().map(Message::getContent).toList();
    }

    private Map<UUID, Instant> findLastMessageAt(List<UUID> channelIds) {
        return messageRepository.findLastMessageAtByChannelIdIn(channelIds).stream()
                .collect(Collectors.toMap(MessageRepository.ChannelLastMessageAt::getChannelId,
                        MessageRepository.ChannelLastMessageAt::getLastMessageAt));
    }
}
