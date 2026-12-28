package com.sprint.mission.discodeit.repository;

import static org.assertj.core.api.Assertions.*;
import com.sprint.mission.discodeit.entity.*;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

@org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase(replace = org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE)
@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing
class MessageRepositoryTest {
    @Autowired MessageRepository repository;
    @Autowired EntityManager em;

    private Channel channel() {
        Channel channel = new Channel(ChannelType.PUBLIC, "general", null);
        em.persist(channel);
        return channel;
    }

    private Message save(Channel channel, String content, Instant time) {
        User user = new User("u" + UUID.randomUUID().toString().substring(0, 8),
                UUID.randomUUID() + "@test.com", "password", null);
        new UserStatus(user, Instant.now());
        em.persist(user);
        Message message = repository.saveAndFlush(new Message(content, channel, user, new ArrayList<>()));
        // 감사 시각을 SQL로 고정해 커서 경계와 정렬을 실행 속도에 의존하지 않고 검증한다.
        em.createNativeQuery("update messages set created_at = :time where id = :id")
                .setParameter("time", time).setParameter("id", message.getId()).executeUpdate();
        em.clear();
        return message;
    }

    @Test void cursorQuerySortsAndDetectsNextSlice() {
        Channel channel = channel();
        Instant base = Instant.parse("2026-01-01T00:00:00Z");
        save(channel, "old", base);
        save(channel, "new", base.plusSeconds(1));
        Slice<Message> slice = repository.findAllByChannelIdWithAuthor(channel.getId(), base.plusSeconds(2),
                PageRequest.of(0, 1, Sort.by("createdAt").descending()));
        assertThat(slice.getContent()).extracting(Message::getContent).containsExactly("new");
        assertThat(slice.hasNext()).isTrue();
        assertThat(slice.getContent().get(0).getAuthor().getStatus()).isNotNull();
    }

    @Test void cursorExcludesEqualOrNewerMessagesAndOtherChannels() {
        Channel channel = channel();
        Instant base = Instant.parse("2026-01-01T00:00:00Z");
        save(channel, "boundary", base);
        save(channel(), "other", base.minusSeconds(1));
        assertThat(repository.findAllByChannelIdWithAuthor(channel.getId(), base,
                PageRequest.of(0, 10))).isEmpty();
    }

    @Test void latestMessageQueryReturnsMaximumTime() {
        Channel channel = channel();
        Instant base = Instant.parse("2026-01-01T00:00:00Z");
        save(channel, "old", base);
        save(channel, "new", base.plusSeconds(1));
        assertThat(repository.findLastMessageAtByChannelId(channel.getId())).contains(base.plusSeconds(1));
    }

    @Test void latestMessageQueryReturnsEmptyForUnknownChannel() {
        assertThat(repository.findLastMessageAtByChannelId(UUID.randomUUID())).isEmpty();
    }

    @Test void deleteByChannelPreservesOtherChannels() {
        Channel target = channel();
        save(target, "target", Instant.now());
        Message other = save(channel(), "other", Instant.now());
        repository.deleteAllByChannelId(target.getId());
        repository.flush();
        em.clear();
        assertThat(repository.findAll()).extracting(Message::getId).containsExactly(other.getId());
    }

    @Test void deletingUnknownChannelPreservesMessages() {
        Message message = save(channel(), "keep", Instant.now());
        repository.deleteAllByChannelId(UUID.randomUUID());
        repository.flush();
        assertThat(repository.existsById(message.getId())).isTrue();
    }
}
