package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.repository.*;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ChannelIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ChannelRepository channels;
    @Autowired UserRepository users;
    @Autowired MessageRepository messages;
    @Autowired ReadStatusRepository readStatuses;
    @Autowired EntityManager em;

    private User user() {
        User user = new User("tester", "tester@test.com", "password", null);
        new UserStatus(user, Instant.now());
        return users.saveAndFlush(user);
    }

    @Test void createPublicPersistsChannel() throws Exception {
        mvc.perform(post("/api/channels/public").contentType("application/json")
                .content("{\"name\":\"general\",\"description\":\"notice\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.type").value("PUBLIC"));
        em.flush();
        em.clear();
        assertThat(channels.findAll()).singleElement().satisfies(channel -> {
            assertThat(channel.getName()).isEqualTo("general");
            assertThat(channel.getDescription()).isEqualTo("notice");
        });
    }

    @Test void createPublicRejectsBlankNameWithoutSaving() throws Exception {
        mvc.perform(post("/api/channels/public").contentType("application/json").content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        assertThat(channels.count()).isZero();
    }

    @Test void createPrivatePersistsParticipantReadStatus() throws Exception {
        UUID userId = user().getId();
        mvc.perform(post("/api/channels/private").contentType("application/json")
                .content("{\"participantIds\":[\"" + userId + "\"]}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.type").value("PRIVATE"))
                .andExpect(jsonPath("$.participants[0].id").value(userId.toString()));
        em.flush();
        em.clear();
        assertThat(readStatuses.findAllByUserId(userId)).singleElement().satisfies(readStatus -> {
            assertThat(readStatus.getChannel().getType()).isEqualTo(ChannelType.PRIVATE);
            assertThat(readStatus.getLastReadAt()).isNotNull();
        });
    }

    @Test void createPrivateRejectsEmptyParticipantsWithoutSaving() throws Exception {
        mvc.perform(post("/api/channels/private").contentType("application/json").content("{\"participantIds\":[]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        assertThat(channels.count()).isZero();
        assertThat(readStatuses.count()).isZero();
    }

    @Test void updatePersistsPublicChannelChanges() throws Exception {
        UUID id = channels.saveAndFlush(new Channel(ChannelType.PUBLIC, "general", "notice")).getId();
        mvc.perform(patch("/api/channels/{id}", id).contentType("application/json")
                .content("{\"newName\":\"updated\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("updated"));
        em.flush();
        em.clear();
        Channel saved = channels.findById(id).orElseThrow();
        assertThat(saved.getName()).isEqualTo("updated");
        assertThat(saved.getDescription()).isEqualTo("notice");
    }

    @Test void updatePrivateChannelIsRejected() throws Exception {
        UUID id = channels.saveAndFlush(new Channel(ChannelType.PRIVATE, null, null)).getId();
        mvc.perform(patch("/api/channels/{id}", id).contentType("application/json")
                .content("{\"newName\":\"updated\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"));
    }

    @Test void deleteRemovesChannelMessagesAndReadStatuses() throws Exception {
        User user = user();
        Channel channel = channels.saveAndFlush(new Channel(ChannelType.PUBLIC, "general", null));
        messages.saveAndFlush(new Message("hello", channel, user, new ArrayList<>()));
        readStatuses.saveAndFlush(new ReadStatus(user, channel, Instant.now()));
        UUID id = channel.getId();
        mvc.perform(delete("/api/channels/{id}", id)).andExpect(status().isNoContent());
        em.flush();
        em.clear();
        assertThat(channels.existsById(id)).isFalse();
        assertThat(messages.count()).isZero();
        assertThat(readStatuses.count()).isZero();
        assertThat(users.existsById(user.getId())).isTrue();
    }

    @Test void deleteMissingChannelReturnsNotFound() throws Exception {
        mvc.perform(delete("/api/channels/{id}", UUID.randomUUID())).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }
}
