package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.fixture.ChannelFixture;
import java.time.Instant;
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
public class ChannelRepositoryTest {
    @Autowired
    private ChannelRepository channelRepository;

    @Test
    @DisplayName("사용자가 조회할 수 있는 채널을 커서 기준으로 조회한다")
    void findAllByUserIdWithCursor_success() throws InterruptedException {
        // given
        channelRepository.save(ChannelFixture.defaultChannel());
        Thread.sleep(20);
        channelRepository.save(ChannelFixture.defaultChannel());
        Thread.sleep(20);
        channelRepository.save(ChannelFixture.defaultChannel());
        channelRepository.flush();
        Instant cursor = Instant.now().plusSeconds(10);

        // when
        Slice<Channel> result =
                channelRepository.findAllByUserIdWithCursor(null, cursor, PageRequest.of(0, 2));

        // then
        assertThat(result.getContent()).hasSize(2)
                .extracting(Channel::getType)
                .containsOnly(ChannelType.PUBLIC);
        assertThat(result.hasNext()).isTrue();
    }

    @Test
    @DisplayName("커서 이전에 생성된 채널이 없으면 빈 슬라이스를 반환한다")
    void findAllByUserIdWithCursor_fail_empty() {
        // given
        channelRepository.saveAndFlush(ChannelFixture.defaultChannel());

        // when
        Slice<Channel> result =
                channelRepository.findAllByUserIdWithCursor(null, Instant.MIN, PageRequest.of(0, 10));

        // then
        assertThat(result.getContent()).isEmpty();
        assertThat(result.hasNext()).isFalse();
    }
}
