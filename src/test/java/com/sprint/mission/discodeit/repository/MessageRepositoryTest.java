package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@EnableJpaAuditing
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MessageRepositoryTest {

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private ChannelRepository channelRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private static final Instant FIRST_TIME = Instant.parse("2026-12-01T09:00:00Z");
    private static final Instant SECOND_TIME = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant THIRD_TIME = Instant.parse("2026-12-01T11:00:00Z");

    private Channel channel;
    private Channel otherChannel;
    private Channel emptyChannel;

    private User author;

    private Message firstMessage;
    private Message secondMessage;
    private Message thirdMessage;

    @BeforeEach
    void setUp() {
        author = userRepository.saveAndFlush(
                new User("testUser", "password123", "test@example.com"));

        channel = channelRepository.saveAndFlush(
                new Channel(ChannelType.PUBLIC, "채널 A", "테스트 채널입니다."));
        otherChannel = channelRepository.saveAndFlush(
                new Channel(ChannelType.PUBLIC, "채널 B", "다른 채널입니다."));
        emptyChannel = channelRepository.saveAndFlush(
                new Channel(ChannelType.PUBLIC, "채널 C", "메시지가 없는 채널입니다."));

        firstMessage = saveMessage("첫 번째 메시지", channel, FIRST_TIME);
        secondMessage = saveMessage("두 번째 메시지", channel, SECOND_TIME);
        thirdMessage = saveMessage("세 번째 메시지", channel, THIRD_TIME);

        saveMessage("다른 채널의 메시지", otherChannel, THIRD_TIME);

        entityManager.clear();
    }

    // ==================== 채널별 메시지 조회 ====================

    @Test
    @DisplayName("특정 채널에 속한 메시지만 조회한다")
    void findByChannelId_success() {
        // when
        List<Message> result = messageRepository.findByChannelId(channel.getId());

        // then
        assertEquals(3, result.size());

        for (Message message : result) {
            assertEquals(channel.getId(), message.getChannel().getId());
        }
    }

    @Test
    @DisplayName("메시지가 없는 채널을 조회하면 빈 리스트를 반환한다")
    void findByChannelId_notFound() {
        // when
        List<Message> result = messageRepository.findByChannelId(emptyChannel.getId());

        // then
        assertTrue(result.isEmpty());
    }

    // ==================== 페이징 및 정렬 ====================

    @Test
    @DisplayName("메시지를 생성 시각 내림차순으로 첫 번째 페이지에서 조회한다")
    void findByChannelId_firstPage_success() {
        // given
        Pageable pageable = PageRequest.of(
                0,
                2,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        // when
        Slice<Message> result = messageRepository.findByChannelId(channel.getId(), pageable);

        // then
        assertEquals(2, result.getContent().size());
        assertEquals(thirdMessage.getId(), result.getContent().get(0).getId());
        assertEquals(secondMessage.getId(), result.getContent().get(1).getId());

        assertTrue(result.hasNext());
    }

    @Test
    @DisplayName("다음 페이지의 메시지를 정상적으로 조회한다")
    void findByChannelId_nextPage_success() {
        // given
        Pageable pageable = PageRequest.of(
                1,
                2,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        // when
        Slice<Message> result = messageRepository.findByChannelId(channel.getId(), pageable);

        // then
        assertEquals(1, result.getContent().size());
        assertEquals(firstMessage.getId(), result.getContent().get(0).getId());

        assertFalse(result.hasNext());
    }

    @Test
    @DisplayName("메시지가 없는 채널은 빈 페이지를 반환한다")
    void findByChannelId_emptyPage() {
        // given
        Pageable pageable = PageRequest.of(
                0,
                2,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        // when
        Slice<Message> result = messageRepository.findByChannelId(emptyChannel.getId(), pageable);

        // then
        assertTrue(result.getContent().isEmpty());
        assertFalse(result.hasNext());
    }

    // ==================== 커서 기반 메시지 조회 ====================

    @Test
    @DisplayName("커서보다 이전에 생성된 메시지만 조회한다")
    void findByChannelIdAndCreatedAtBefore_success() {
        // given
        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        // when
        Slice<Message> result = messageRepository.findByChannelIdAndCreatedAtBefore(
                channel.getId(), SECOND_TIME, pageable);

        // then
        assertEquals(1, result.getContent().size());
        assertEquals(firstMessage.getId(), result.getContent().get(0).getId());

        assertFalse(result.hasNext());
    }

    @Test
    @DisplayName("커서 이전에 생성된 메시지가 없으면 빈 페이지를 반환한다")
    void findByChannelIdAndCreatedAtBefore_notFound() {
        // given
        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        // when
        Slice<Message> result = messageRepository.findByChannelIdAndCreatedAtBefore(
                channel.getId(), FIRST_TIME, pageable);

        // then
        assertTrue(result.getContent().isEmpty());
        assertFalse(result.hasNext());
    }

    // ==================== 마지막 메시지 시각 조회 ====================

    @Test
    @DisplayName("채널의 마지막 메시지 생성 시각을 조회한다")
    void findLastMessageAtByChannelId_success() {
        // when
        Optional<Instant> result = messageRepository.findLastMessageAtByChannelId(channel.getId());

        // then
        assertTrue(result.isPresent());
        assertEquals(THIRD_TIME, result.get());
    }

    @Test
    @DisplayName("메시지가 없는 채널의 마지막 메시지 시각은 빈 Optional을 반환한다")
    void findLastMessageAtByChannelId_notFound() {
        // when
        Optional<Instant> result = messageRepository.findLastMessageAtByChannelId(emptyChannel.getId());

        // then
        assertTrue(result.isEmpty());
    }

    // ==================== 여러 채널의 마지막 메시지 시각 조회 ====================

    @Test
    @DisplayName("여러 채널의 마지막 메시지 생성 시각을 조회한다")
    void findLastMessageAtByChannelIds_success() {
        // given
        List<UUID> channelIds = List.of(
                channel.getId(), otherChannel.getId(), emptyChannel.getId());

        // when
        List<Object[]> result = messageRepository.findLastMessageAtByChannelIds(channelIds);

        // then
        assertEquals(2, result.size());

        Map<UUID, Instant> lastMessageAtMap = new HashMap<>();

        for (Object[] row : result) {
            lastMessageAtMap.put((UUID) row[0], (Instant) row[1]);
        }

        assertEquals(THIRD_TIME, lastMessageAtMap.get(channel.getId()));
        assertEquals(THIRD_TIME, lastMessageAtMap.get(otherChannel.getId()));

        assertFalse(lastMessageAtMap.containsKey(emptyChannel.getId()));
    }

    @Test
    @DisplayName("조회 대상 채널에 메시지가 없으면 빈 리스트를 반환한다")
    void findLastMessageAtByChannelIds_notFound() {
        // when
        List<Object[]> result = messageRepository.findLastMessageAtByChannelIds(
                List.of(emptyChannel.getId()));

        // then
        assertTrue(result.isEmpty());
    }

    // ==================== 공통 테스트 데이터 ====================

    private Message saveMessage(String content, Channel channel, Instant createdAt) {
        Message message = messageRepository.saveAndFlush(
                new Message(content, channel, author, List.of()));

        jdbcTemplate.update(
                "UPDATE messages SET created_at = ? WHERE id = ?",
                createdAt.atOffset(ZoneOffset.UTC),
                message.getId());

        return message;
    }
}
