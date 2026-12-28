package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@EnableJpaAuditing
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ChannelRepositoryTest {

    @Autowired
    private ChannelRepository channelRepository;

    // ==================== 채널 유형별 조회 ====================

    @Test
    @DisplayName("공개 채널만 조회한다")
    void findByType_public_success() {
        // given
        Channel publicChannel = channelRepository.saveAndFlush(
                new Channel(ChannelType.PUBLIC, "일반 채널", "공개 채널입니다."));

        channelRepository.saveAndFlush(
                new Channel(ChannelType.PRIVATE, null, null));

        // when
        List<Channel> result = channelRepository.findByType(ChannelType.PUBLIC);

        // then
        assertEquals(1, result.size());
        assertEquals(publicChannel.getId(), result.get(0).getId());
        assertEquals(ChannelType.PUBLIC, result.get(0).getType());
    }

    @Test
    @DisplayName("비공개 채널만 조회한다")
    void findByType_private_success() {
        // given
        channelRepository.saveAndFlush(
                new Channel(ChannelType.PUBLIC, "일반 채널", "공개 채널입니다."));

        Channel privateChannel = channelRepository.saveAndFlush(
                new Channel(ChannelType.PRIVATE, null, null));

        // when
        List<Channel> result = channelRepository.findByType(ChannelType.PRIVATE);

        // then
        assertEquals(1, result.size());
        assertEquals(privateChannel.getId(), result.get(0).getId());
        assertEquals(ChannelType.PRIVATE, result.get(0).getType());
    }

    @Test
    @DisplayName("해당 유형의 채널이 존재하지 않으면 빈 리스트를 반환한다")
    void findByType_notFound() {
        // given
        channelRepository.saveAndFlush(
                new Channel(ChannelType.PUBLIC, "일반 채널", "공개 채널입니다."));

        // when
        List<Channel> result = channelRepository.findByType(ChannelType.PRIVATE);

        // then
        assertTrue(result.isEmpty());
    }
}
