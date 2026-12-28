package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ChannelRepositoryTest {

    @Autowired
    ChannelRepository channelRepository;
    @Autowired
    UserRepository userRepository;
    @Autowired
    TestEntityManager em;

    private User saveUser() {
        User user = new User("tester", "test@test.com", "password123", null);
        new UserStatus(user, Instant.now());
        return userRepository.save(user);
    }

    private Channel savePublicChannel(String name) {
        return channelRepository.save(new Channel(ChannelType.PUBLIC, name, "공용 채널입니다."));
    }

    private Channel savePrivateChannel() {
        return channelRepository.save(new Channel(ChannelType.PRIVATE, null, null));
    }

    @Test
    @DisplayName("채널 이름 존재 확인 성공 테스트")
    void existsByNameSuccess() {
        // given
        savePublicChannel("public channel");
        em.flush();
        em.clear();

        // when
        boolean result = channelRepository.existsByName("public channel");

        // then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("채널 이름 존재 확인 실패 테스트 - 없는 이름")
    void existsByNameFail() {
        // given
        savePublicChannel("public channel");
        em.flush();
        em.clear();

        // when
        boolean result = channelRepository.existsByName("unknown channel");

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("채널 목록 조회 성공 테스트 - 공개 채널과 참여한 비공개 채널만 조회")
    void findAllByTypeOrIdInSuccess() {
        // given
        Channel publicChannel = savePublicChannel("public channel");
        Channel joinedChannel = savePrivateChannel();
        Channel notJoinedChannel = savePrivateChannel();
        em.flush();
        em.clear();

        // when
        List<Channel> result = channelRepository.findAllByTypeOrIdIn(
                ChannelType.PUBLIC, List.of(joinedChannel.getId()));

        // then
        assertThat(result)
                .extracting(Channel::getId)
                .containsExactlyInAnyOrder(publicChannel.getId(), joinedChannel.getId())
                .doesNotContain(notJoinedChannel.getId());
    }

    @Test
    @DisplayName("채널 목록 조회 성공 테스트 - 참여한 비공개 채널이 없으면 공개 채널만 조회")
    void findAllByTypeOrIdInOnlyPublic() {
        // given
        Channel publicChannel = savePublicChannel("public channel");
        savePrivateChannel();
        em.flush();
        em.clear();

        // when
        List<Channel> result =
                channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of());

        // then
        assertThat(result)
                .extracting(Channel::getId)
                .containsExactly(publicChannel.getId());
    }

    @Test
    @DisplayName("채널 목록 조회 실패 테스트 - 조건에 맞는 채널이 없음")
    void findAllByTypeOrIdInEmpty() {
        // given
        savePrivateChannel();
        em.flush();
        em.clear();

        // when
        List<Channel> result =
                channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of());

        // then
        assertThat(result).isEmpty();
    }
}