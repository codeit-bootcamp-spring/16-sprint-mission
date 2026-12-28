package com.sprint.mission.discodeit.sprint7.integration;

import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.repository.MessageRepository;
import org.junit.jupiter.api.BeforeEach;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.name=discodeit_integration")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MessageIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private UserRepository users;
    @Autowired private ChannelRepository channels;
    @Autowired private MessageRepository messages;

    @AfterTransaction
    void verifyRollback() {
        assertThat(messages.count()).isZero();
        assertThat(channels.count()).isZero();
        assertThat(users.count()).isZero();
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    @Autowired private tools.jackson.databind.ObjectMapper mapper;
    private User author;
    private Channel channel;

    @BeforeEach
    void prepareMessageContext() {
        author = users.saveAndFlush(new User("alice", "alice@example.com", "password123"));
        channel = channels.saveAndFlush(new Channel("general", "description"));
    }

    private Message saveMessage() {
        return messages.saveAndFlush(new Message("hello", author, channel));
    }

    private MockMultipartFile messagePart(UUID channelId) {
        String json = """
                {"content":"hello","authorId":"%s","channelId":"%s"}
                """.formatted(author.getId(), channelId);
        return new MockMultipartFile("messageCreateRequest", "", APPLICATION_JSON.toString(),
                json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void createMessagePersistsContent() throws Exception {
        mvc.perform(multipart("/api/messages").file(messagePart(channel.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author.id").value(author.getId().toString()))
                .andExpect(jsonPath("$.channelId").value(channel.getId().toString()));

        flushAndClear();
        assertThat(messages.findAll()).extracting(Message::getContent).containsExactly("hello");
    }

    @Test
    void missingChannelPreventsMessageCreation() throws Exception {
        mvc.perform(multipart("/api/messages").file(messagePart(UUID.randomUUID())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
        assertThat(messages.count()).isZero();
    }

    @Test
    void updateMessagePersistsContent() throws Exception {
        var id = saveMessage().getId();
        mvc.perform(patch("/api/messages/{id}", id).contentType(APPLICATION_JSON)
                        .content("{\"newContent\":\"edited\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("edited"));

        flushAndClear();
        assertThat(messages.findById(id).orElseThrow().getContent()).isEqualTo("edited");
    }

    @Test
    void updateMissingMessageReturnsNotFound() throws Exception {
        mvc.perform(patch("/api/messages/{id}", UUID.randomUUID()).contentType(APPLICATION_JSON)
                        .content("{\"newContent\":\"edited\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void firstPageContainsSavedMessage() throws Exception {
        var id = saveMessage().getId();
        mvc.perform(get("/api/messages").param("channelId", channel.getId().toString()).param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.content[0].id").value(id.toString()));
    }

    @Test
    void negativePageIsRejected() throws Exception {
        mvc.perform(get("/api/messages").param("channelId", channel.getId().toString()).param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void cursorReturnsNextMessageWithoutRepeatingFirst() throws Exception {
        saveMessage();
        messages.saveAndFlush(new Message("second", author, channel));
        // Read the cursor timestamp at database precision, as a separate request would.
        flushAndClear();
        var first = mvc.perform(get("/api/messages").param("channelId", channel.getId().toString())
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andReturn();
        var page = mapper.readTree(first.getResponse().getContentAsByteArray());
        var cursor = page.get("nextCursor");
        String firstId = page.get("content").get(0).get("id").asString();
        assertThat(cursor.get("id").asString()).isEqualTo(firstId);

        mvc.perform(get("/api/messages").param("channelId", channel.getId().toString())
                        .param("size", "1").param("cursor", cursor.get("createdAt").asString())
                        .param("cursorId", firstId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(org.hamcrest.Matchers.not(firstId)));
    }

    @Test
    void cursorSizeOver50IsRejected() throws Exception {
        mvc.perform(get("/api/messages").param("channelId", channel.getId().toString()).param("size", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void deleteMessageRemovesRow() throws Exception {
        var id = saveMessage().getId();
        mvc.perform(delete("/api/messages/{id}", id))
                .andExpect(status().isNoContent());

        flushAndClear();
        assertThat(messages.existsById(id)).isFalse();
    }

    @Test
    void deleteMissingMessageReturnsNotFound() throws Exception {
        mvc.perform(delete("/api/messages/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }
}
