package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing(modifyOnCreate = false)
class ChannelRepositoryTest {

    @Autowired
    private ChannelRepository channelRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("Public 채널과 참여 중인 Private 채널을 중복 없이 조회")
    void find_all_by_user_id_success_test() {
        // given
        User user = saveUser("user1");
        User other = saveUser("user2");
        Channel publicChannel = saveChannel(ChannelType.PUBLIC);
        Channel privateChannel = saveChannel(ChannelType.PRIVATE);
        join(user, publicChannel);
        join(user, privateChannel);
        join(other, publicChannel);
        join(other, privateChannel);

        // when
        List<Channel> result = channelRepository.findAllByUserId(user.getId());

        // then
        assertSameIds(List.of(publicChannel, privateChannel), result);
    }

    @Test
    @DisplayName("다른 유저만 참여 중인 Private 채널은 조회되지 않음")
    void find_all_by_user_id_not_joined_private_test() {
        // given
        User user = saveUser("user1");
        User other = saveUser("user2");
        Channel publicChannel = saveChannel(ChannelType.PUBLIC);
        join(other, saveChannel(ChannelType.PRIVATE));

        // when
        List<Channel> result = channelRepository.findAllByUserId(user.getId());

        // then
        assertSameIds(List.of(publicChannel), result);
    }

    @Test
    @DisplayName("볼 수 있는 채널이 없을 경우 빈 목록 반환")
    void find_all_by_user_id_empty_test() {
        // given
        saveChannel(ChannelType.PRIVATE);

        // when, then
        assertTrue(channelRepository.findAllByUserId(UUID.randomUUID()).isEmpty());
    }

    private User saveUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPassword("password1!");
        return entityManager.persist(user);
    }

    private Channel saveChannel(ChannelType type) {
        Channel channel = new Channel();
        channel.setType(type);
        return entityManager.persist(channel);
    }

    private void join(User user, Channel channel) {
        ReadStatus readStatus = new ReadStatus();
        readStatus.setUser(user);
        readStatus.setChannel(channel);
        entityManager.persist(readStatus);
    }

    // 정렬을 지정하지 않은 쿼리라 순서는 비교하지 않는다
    private void assertSameIds(List<Channel> expected, List<Channel> actual) {
        assertEquals(expected.stream().map(Channel::getId).sorted().toList(),
                actual.stream().map(Channel::getId).sorted().toList());
    }
}
