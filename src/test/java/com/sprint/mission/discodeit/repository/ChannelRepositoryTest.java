package com.sprint.mission.discodeit.repository;

import static org.assertj.core.api.Assertions.*;
import com.sprint.mission.discodeit.entity.*;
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
class ChannelRepositoryTest {
    @Autowired ChannelRepository repository;

    @Test void queryIncludesPublicAndSelectedPrivateChannels() {
        Channel publicChannel = repository.save(new Channel(ChannelType.PUBLIC, "general", "notice"));
        Channel selected = repository.save(new Channel(ChannelType.PRIVATE, null, null));
        repository.save(new Channel(ChannelType.PRIVATE, null, null));
        assertThat(repository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of(selected.getId())))
                .containsExactlyInAnyOrder(publicChannel, selected);
    }

    @Test void queryExcludesUnselectedPrivateChannels() {
        repository.save(new Channel(ChannelType.PRIVATE, null, null));
        assertThat(repository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of(UUID.randomUUID()))).isEmpty();
    }

    @Test void emptySelectionStillReturnsPublicChannels() {
        Channel channel = repository.save(new Channel(ChannelType.PUBLIC, "general", null));
        assertThat(repository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of())).containsExactly(channel);
    }

    @Test void pagingSortsAndLimitsChannels() {
        repository.save(new Channel(ChannelType.PUBLIC, "alpha", null));
        Channel beta = repository.save(new Channel(ChannelType.PUBLIC, "beta", null));
        Page<Channel> page = repository.findAll(PageRequest.of(0, 1, Sort.by("name").descending()));
        assertThat(page.getContent()).containsExactly(beta);
        assertThat(page.hasNext()).isTrue();
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test void pageBeyondLastReturnsNoChannels() {
        repository.save(new Channel(ChannelType.PUBLIC, "general", null));
        assertThat(repository.findAll(PageRequest.of(2, 1, Sort.by("name")))).isEmpty();
    }
}
