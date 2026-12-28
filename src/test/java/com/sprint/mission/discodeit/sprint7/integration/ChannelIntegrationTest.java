package com.sprint.mission.discodeit.sprint7.integration;

import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.entity.ChannelType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.name=discodeit_integration")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ChannelIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private UserRepository users;
    @Autowired private ChannelRepository channels;

    @AfterTransaction
    void verifyRollback() {
        assertThat(channels.count()).isZero();
        assertThat(users.count()).isZero();
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    private Channel saveChannel() {
        return channels.saveAndFlush(new Channel("general", "description"));
    }

    private String privateRequest(UUID first, UUID second) {
        return """
                {"participantIds":["%s","%s"]}
                """.formatted(first, second);
    }

    @Test
    void createPublicChannelPersistsName() throws Exception {
        mvc.perform(post("/api/channels/public").contentType(APPLICATION_JSON)
                        .content("{\"name\":\"general\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("general"));

        flushAndClear();
        assertThat(channels.findAll()).extracting(Channel::getName).containsExactly("general");
    }

    @Test
    void nameOver100CharactersDoesNotCreateChannel() throws Exception {
        mvc.perform(post("/api/channels/public").contentType(APPLICATION_JSON)
                        .content("{\"name\":\"%s\"}".formatted("a".repeat(101))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        assertThat(channels.count()).isZero();
    }

    @Test
    void createPrivateChannelIncludesBothParticipants() throws Exception {
        var first = users.saveAndFlush(new User("alice", "alice@example.com", "password123"));
        var second = users.saveAndFlush(new User("bob", "bob@example.com", "password123"));
        mvc.perform(post("/api/channels/private").contentType(APPLICATION_JSON)
                        .content(privateRequest(first.getId(), second.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PRIVATE"))
                .andExpect(jsonPath("$.participants[*].id").value(org.hamcrest.Matchers.containsInAnyOrder(
                        first.getId().toString(), second.getId().toString())));

        flushAndClear();
        assertThat(channels.findAll()).extracting(Channel::getType).containsExactly(ChannelType.PRIVATE);
    }

    @Test
    void missingParticipantPreventsPrivateChannelCreation() throws Exception {
        var first = users.saveAndFlush(new User("alice", "alice@example.com", "password123"));
        mvc.perform(post("/api/channels/private").contentType(APPLICATION_JSON)
                        .content(privateRequest(first.getId(), UUID.randomUUID())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
        assertThat(channels.count()).isZero();
    }

    @Test
    void updatePublicChannelPersistsName() throws Exception {
        var id = saveChannel().getId();
        mvc.perform(patch("/api/channels/{id}", id).contentType(APPLICATION_JSON)
                        .content("{\"newName\":\"notice\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("notice"));

        flushAndClear();
        assertThat(channels.findById(id).orElseThrow().getName()).isEqualTo("notice");
    }

    @Test
    void privateChannelCannotBeRenamed() throws Exception {
        var id = channels.saveAndFlush(new Channel(ChannelType.PRIVATE, null, null)).getId();
        mvc.perform(patch("/api/channels/{id}", id).contentType(APPLICATION_JSON)
                        .content("{\"newName\":\"notice\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"))
                .andExpect(jsonPath("$.details.channelId").value(id.toString()));

        flushAndClear();
        assertThat(channels.findById(id).orElseThrow().getName()).isNull();
    }

    @Test
    void deleteChannelRemovesRow() throws Exception {
        var id = saveChannel().getId();
        mvc.perform(delete("/api/channels/{id}", id))
                .andExpect(status().isNoContent());

        flushAndClear();
        assertThat(channels.existsById(id)).isFalse();
    }

    @Test
    void deleteMissingChannelReturnsNotFound() throws Exception {
        mvc.perform(delete("/api/channels/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }
}
