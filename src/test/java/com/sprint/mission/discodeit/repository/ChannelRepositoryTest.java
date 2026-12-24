package com.sprint.mission.discodeit.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@EnableJpaAuditing
@ActiveProfiles("test")
// application-test.yaml의 H2 설정이 기본 임베디드 DB로 교체되지 않게 한다.
@AutoConfigureTestDatabase(replace = Replace.NONE)
class ChannelRepositoryTest {

    @Autowired
    private ChannelRepository channelRepository;
    @Autowired
    private TestEntityManager em;

    @Test
    @DisplayName("findAllByTypeOrIdIn 성공: 공개 채널과 ID가 포함된 비공개 채널을 조회한다")
    void findAllByTypeOrIdIn_success() {
        // given
        Channel publicChannel = em.persist(new Channel(ChannelType.PUBLIC, "공지", "공지 채널"));
        Channel joined = em.persist(new Channel(ChannelType.PRIVATE, null, null));
        Channel notJoined = em.persist(new Channel(ChannelType.PRIVATE, null, null));
        em.flush();
        em.clear();

        // when
        List<Channel> result = channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC,
                List.of(joined.getId()));

        // then
        assertThat(result).extracting(Channel::getId)
                .containsExactlyInAnyOrder(publicChannel.getId(), joined.getId())
                .doesNotContain(notJoined.getId());
    }

    @Test
    @DisplayName("findAllByTypeOrIdIn 실패: 조건에 맞는 채널이 없으면 빈 목록을 반환한다")
    void findAllByTypeOrIdIn_notFound() {
        // given
        em.persist(new Channel(ChannelType.PRIVATE, null, null));
        em.flush();
        em.clear();

        // when
        List<Channel> result = channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of());

        // then
        assertThat(result).isEmpty();
    }
}