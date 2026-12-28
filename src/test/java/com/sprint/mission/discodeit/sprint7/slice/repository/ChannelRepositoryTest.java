package com.sprint.mission.discodeit.sprint7.slice.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.repository.ChannelRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(showSql = false, properties = "spring.datasource.name=discodeit_repository")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@EnableJpaAuditing
class ChannelRepositoryTest {

    @Autowired
    private ChannelRepository channels;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findAllByTypeSeparatesPublicAndPrivateChannels() {
        var general = new Channel("general", "description");
        var direct = new Channel(ChannelType.PRIVATE, null, null);
        channels.saveAllAndFlush(List.of(general, direct));
        entityManager.clear();

        var visible = channels.findAllByType(ChannelType.PUBLIC);
        var privateChannels = channels.findAllByType(ChannelType.PRIVATE);

        assertEquals(List.of(general.getId()), visible.stream().map(Channel::getId).toList());
        assertEquals(List.of(direct.getId()), privateChannels.stream().map(Channel::getId).toList());
    }

    @Test
    void findAllByTypeReturnsEmptyWhenNoPrivateChannelsExist() {
        channels.saveAndFlush(new Channel("general", "description"));
        assertTrue(channels.findAllByType(ChannelType.PRIVATE).isEmpty());
    }
}
