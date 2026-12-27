package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.repository.*;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MessageIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired MessageRepository messages;
    @Autowired ChannelRepository channels;
    @Autowired UserRepository users;
    @Autowired EntityManager em;

    private Channel channel() {
        return channels.saveAndFlush(new Channel(ChannelType.PUBLIC, "general", null));
    }

    private User user() {
        User user = new User("tester", "tester@test.com", "password", null);
        new UserStatus(user, Instant.now());
        return users.saveAndFlush(user);
    }

    private Message message() {
        return messages.saveAndFlush(new Message("hello", channel(), user(), new ArrayList<>()));
    }

    private MockMultipartFile createRequest(UUID channelId, UUID authorId) {
        String json = "{\"content\":\"hello\",\"channelId\":\"" + channelId + "\",\"authorId\":\"" + authorId + "\"}";
        return new MockMultipartFile("messageCreateRequest", "", "application/json", json.getBytes(StandardCharsets.UTF_8));
    }

    @Test void createPersistsMessageWithChannelAndAuthor() throws Exception {
        UUID channelId = channel().getId();
        UUID authorId = user().getId();
        mvc.perform(multipart("/api/messages").file(createRequest(channelId, authorId)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.content").value("hello"))
                .andExpect(jsonPath("$.author.id").value(authorId.toString()));
        em.flush();
        em.clear();
        assertThat(messages.findAll()).singleElement().satisfies(message -> {
            assertThat(message.getContent()).isEqualTo("hello");
            assertThat(message.getChannel().getId()).isEqualTo(channelId);
            assertThat(message.getAuthor().getId()).isEqualTo(authorId);
        });
    }

    @Test void createMissingChannelReturnsNotFoundWithoutSaving() throws Exception {
        mvc.perform(multipart("/api/messages").file(createRequest(UUID.randomUUID(), user().getId())))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
        assertThat(messages.count()).isZero();
    }

    @Test void updatePersistsNewContent() throws Exception {
        UUID id = message().getId();
        mvc.perform(patch("/api/messages/{id}", id).contentType("application/json")
                .content("{\"newContent\":\"updated\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").value("updated"));
        em.flush();
        em.clear();
        assertThat(messages.findById(id).orElseThrow().getContent()).isEqualTo("updated");
    }

    @Test void updateMissingMessageReturnsNotFound() throws Exception {
        mvc.perform(patch("/api/messages/{id}", UUID.randomUUID()).contentType("application/json")
                .content("{\"newContent\":\"updated\"}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test void deleteRemovesMessageAndPreservesChannelAndAuthor() throws Exception {
        Message message = message();
        UUID id = message.getId();
        UUID channelId = message.getChannel().getId();
        UUID authorId = message.getAuthor().getId();
        mvc.perform(delete("/api/messages/{id}", id)).andExpect(status().isNoContent());
        em.flush();
        em.clear();
        assertThat(messages.existsById(id)).isFalse();
        assertThat(channels.existsById(channelId)).isTrue();
        assertThat(users.existsById(authorId)).isTrue();
    }

    @Test void deleteMissingMessageReturnsNotFound() throws Exception {
        mvc.perform(delete("/api/messages/{id}", UUID.randomUUID())).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test void listReturnsOnlyRequestedChannelAndSupportsNextCursor() throws Exception {
        Message first = message();
        Channel channel = first.getChannel();
        User user = first.getAuthor();
        Instant base = Instant.parse("2026-01-01T00:00:00Z");
        Message second = messages.saveAndFlush(new Message("new", channel, user, new ArrayList<>()));
        messages.saveAndFlush(new Message("other channel", channel(), user, new ArrayList<>()));
        em.createNativeQuery("update messages set created_at = :time where id = :id")
                .setParameter("time", base).setParameter("id", first.getId()).executeUpdate();
        em.createNativeQuery("update messages set created_at = :time where id = :id")
                .setParameter("time", base.plusSeconds(1)).setParameter("id", second.getId()).executeUpdate();
        em.clear();
        mvc.perform(get("/api/messages").param("channelId", channel.getId().toString())
                .param("cursor", base.plusSeconds(2).toString()).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].content").value("new"))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.nextCursor").value(base.plusSeconds(1).toString()));
        mvc.perform(get("/api/messages").param("channelId", channel.getId().toString())
                .param("cursor", base.plusSeconds(1).toString()).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].content").value("hello"))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test void listWithoutMatchingMessagesReturnsEmptyPage() throws Exception {
        mvc.perform(get("/api/messages").param("channelId", UUID.randomUUID().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.hasNext").value(false));
    }
}
