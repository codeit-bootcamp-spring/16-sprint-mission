package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.fixture.BinaryContentFixture;
import com.sprint.mission.discodeit.fixture.ChannelFixture;
import com.sprint.mission.discodeit.fixture.MessageFixture;
import com.sprint.mission.discodeit.fixture.UserFixture;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@EnableJpaAuditing
public class MessageRepositoryTest {
    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChannelRepository channelRepository;

    @Autowired
    private UserStatusRepository userStatusRepository;

    @Autowired
    private EntityManager em;

    @Test
    @DisplayName("채널 ID와 커서 기준으로 메시지를 슬라이스 조회한다")
    void findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc_success() {
        // given
        User author = saveAuthor();
        Channel channel = saveChannel();
        saveMessage(author, channel, "message1");
        saveMessage(author, channel, "message2");
        saveMessage(author, channel, "message3");
        saveMessage(author, saveChannel(), "other message");
        Instant cursor = Instant.now().plusSeconds(10);

        // when
        Slice<Message> result = messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                channel.getId(), cursor, PageRequest.of(0, 2));

        // then
        assertThat(result.getContent()).hasSize(2)
                .extracting(message -> message.getChannel().getId())
                .containsOnly(channel.getId());
        assertThat(result.hasNext()).isTrue();
    }

    @Test
    @DisplayName("커서 이전에 생성된 메시지가 없으면 빈 슬라이스를 반환한다")
    void findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc_fail_empty() {
        // given
        Channel channel = saveChannel();
        saveMessage(saveAuthor(), channel, "message1");

        // when
        Slice<Message> result = messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                channel.getId(), Instant.MIN, PageRequest.of(0, 10));

        // then
        assertThat(result.getContent()).isEmpty();
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("여러 채널의 최신 메시지를 조회한다")
    void findLatestMessagesByChannels_success() throws InterruptedException {
        // given
        User author = saveAuthor();
        Channel channel1 = saveChannel();
        Channel channel2 = saveChannel();
        saveMessage(author, channel1, "old1");
        saveMessage(author, channel2, "old2");
        Thread.sleep(20);
        saveMessage(author, channel1, "latest1");
        saveMessage(author, channel2, "latest2");

        // when
        List<Message> result = messageRepository.findLatestMessagesByChannels(List.of(channel1, channel2));

        // then
        assertThat(result).extracting(Message::getContent)
                .containsExactlyInAnyOrder("latest1", "latest2");
    }

    @Test
    @DisplayName("메시지가 없는 채널은 최신 메시지 조회 결과에 포함되지 않는다")
    void findLatestMessagesByChannels_fail_empty() {
        // given
        Channel channel = saveChannel();

        // when
        List<Message> result = messageRepository.findLatestMessagesByChannels(List.of(channel));

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("메시지의 첨부파일을 Fetch Join으로 조회한다")
    void fetchAttachmentsByMessages_success() {
        // given
        BinaryContent attachment = BinaryContentFixture.defaultBinaryContent();
        em.persist(attachment);
        Message message = messageRepository.saveAndFlush(MessageFixture.builder()
                .author(saveAuthor())
                .channel(saveChannel())
                .attachments(List.of(attachment))
                .build());
        em.clear();
        List<Message> messages = messageRepository.findAllById(List.of(message.getId()));

        // when
        List<Message> result = messageRepository.fetchAttachmentsByMessages(messages);

        // then
        assertThat(result).hasSize(1);
        assertThat(em.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(result.get(0), "attachments")).isTrue();
        assertThat(result.get(0).getAttachments()).hasSize(1);
    }

    private User saveAuthor() {
        User user = userRepository.save(UserFixture.defaultUser());
        if (user.getStatus() != null) {
            userStatusRepository.save(user.getStatus());
        }
        return user;
    }

    private Channel saveChannel() {
        return channelRepository.save(ChannelFixture.defaultChannel());
    }

    private void saveMessage(User author, Channel channel, String content) {
        messageRepository.saveAndFlush(
                MessageFixture.builder().author(author).channel(channel).content(content).build());
    }
}
