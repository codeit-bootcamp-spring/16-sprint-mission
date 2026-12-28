package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.io.InputStream;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MessageIntegrationTest extends IntegrationTestSupport {

    private static final Instant BASE_TIME = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    BinaryContentStorage binaryContentStorage;

    private User author;
    private Channel channel;

    @BeforeEach
    void setUp() {
        author = saveUser("tester", "test@test.com");
        channel = savePublicChannel("public channel");
    }

    private MockMultipartFile messageCreatePart(String content, UUID channelId, UUID authorId) {
        return jsonPart("messageCreateRequest", """
                {"content": "%s", "channelId": "%s", "authorId": "%s"}
                """.formatted(content, channelId, authorId));
    }

    // createdAt은 저장할 때 자동으로 채워지므로, 저장한 뒤 원하는 시각으로 바꾼다
    private void saveMessageAt(String content, Instant createdAt) {
        Message message = saveMessage(content, channel, author);
        em.flush();
        em.createNativeQuery("UPDATE messages SET created_at = :createdAt WHERE id = :id")
                .setParameter("createdAt", createdAt)
                .setParameter("id", message.getId())
                .executeUpdate();
    }

    @Test
    @DisplayName("메세지 생성 성공 - 메세지와 첨부파일이 저장된다")
    void createMessageSuccess() throws Exception {
        // given
        flushAndClear();
        byte[] bytes = "text".getBytes();
        MockMultipartFile attachment = new MockMultipartFile(
                "attachments", "memo.txt", MediaType.TEXT_PLAIN_VALUE, bytes);

        // when
        mockMvc.perform(multipart("/api/messages")
                        .file(messageCreatePart("hello", channel.getId(), author.getId()))
                        .file(attachment))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("hello"))
                .andExpect(jsonPath("$.channelId").value(channel.getId().toString()))
                .andExpect(jsonPath("$.author.username").value("tester"))
                .andExpect(jsonPath("$.attachments[0].fileName").value("memo.txt"));

        // then
        flushAndClear();
        assertThat(messageRepository.count()).isEqualTo(1);
        Message saved = messageRepository.findAll().get(0);
        assertThat(saved.getContent()).isEqualTo("hello");
        assertThat(saved.getAttachments()).hasSize(1);

        BinaryContent savedFile = saved.getAttachments().get(0);
        try (InputStream inputStream = binaryContentStorage.get(savedFile.getId())) {
            assertThat(inputStream.readAllBytes()).isEqualTo(bytes);
        }
    }

    @Test
    @DisplayName("메세지 생성 실패 - 존재하지 않는 채널 404")
    void createMessageFailByChannelNotFound() throws Exception {
        // given
        flushAndClear();

        // when
        mockMvc.perform(multipart("/api/messages")
                        .file(messageCreatePart("hello", UUID.randomUUID(), author.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));

        // then
        assertThat(messageRepository.count()).isZero();
    }

    @Test
    @DisplayName("메세지 수정 성공 - 변경한 내용이 DB에 반영된다")
    void updateMessageSuccess() throws Exception {
        // given
        UUID messageId = saveMessage("hello", channel, author).getId();
        flushAndClear();

        // when
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent": "updated"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("updated"));

        // then
        flushAndClear();
        assertThat(messageRepository.findById(messageId).orElseThrow().getContent())
                .isEqualTo("updated");
    }

    @Test
    @DisplayName("메세지 수정 실패 - 존재하지 않는 메세지 404")
    void updateMessageFailByNotFound() throws Exception {
        // when, then
        mockMvc.perform(patch("/api/messages/{messageId}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent": "updated"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test
    @DisplayName("메세지 삭제 성공 - DB에서 삭제된다")
    void deleteMessageSuccess() throws Exception {
        // given
        UUID messageId = saveMessage("hello", channel, author).getId();
        flushAndClear();

        // when
        mockMvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNoContent());

        // then
        flushAndClear();
        assertThat(messageRepository.findById(messageId)).isEmpty();
    }

    @Test
    @DisplayName("메세지 삭제 실패 - 존재하지 않는 메세지 404")
    void deleteMessageFailByNotFound() throws Exception {
        // when, then
        mockMvc.perform(delete("/api/messages/{messageId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test
    @DisplayName("메세지 목록 조회 성공 - 커서로 다음 페이지를 이어서 조회한다")
    void findAllByChannelIdSuccess() throws Exception {
        // given
        saveMessageAt("first", BASE_TIME.plusSeconds(10));
        saveMessageAt("second", BASE_TIME.plusSeconds(20));
        saveMessageAt("third", BASE_TIME.plusSeconds(30));
        flushAndClear();

        // when, then - 첫 페이지: 최신순 2개
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channel.getId().toString())
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].content", contains("third", "second")))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.nextCursor").value("2026-01-01T00:00:20Z"));

        // when, then - 다음 페이지: 받은 커서로 남은 1개
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channel.getId().toString())
                        .param("size", "2")
                        .param("cursor", "2026-01-01T00:00:20Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].content", contains("first")))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("메세지 목록 조회 성공 - 메세지가 없으면 빈 목록")
    void findAllByChannelIdEmpty() throws Exception {
        // given
        flushAndClear();

        // when, then
        mockMvc.perform(get("/api/messages").param("channelId", channel.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }
}
