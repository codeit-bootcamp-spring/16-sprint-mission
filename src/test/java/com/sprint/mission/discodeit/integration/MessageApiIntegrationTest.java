package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MessageApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private BinaryContentRepository binaryContentRepository;

    @Autowired
    private BinaryContentStorage storage;

    private User author;
    private Channel channel;

    @BeforeEach
    void setUp() {
        author = new User();
        author.setUsername("user1");
        author.setEmail("user1@example.com");
        author.setPassword("password1!");
        entityManager.persist(author);
        channel = new Channel();
        channel.setType(ChannelType.PUBLIC);
        entityManager.persist(channel);
        flushAndClear();
    }

    @Test
    @DisplayName("메시지를 생성하면 첨부파일과 함께 저장된다")
    void create_message_success() throws Exception {
        // given
        byte[] bytes = {1, 2, 3};

        // when
        mvc.perform(multipart("/api/messages")
                        .file(createRequestPart(channel.getId()))
                        .file(new MockMultipartFile("attachments", "a.png", MediaType.IMAGE_PNG_VALUE, bytes)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("안녕하세요"))
                .andExpect(jsonPath("$.channelId").value(channel.getId().toString()))
                .andExpect(jsonPath("$.author.username").value("user1"))
                .andExpect(jsonPath("$.attachments[0].fileName").value("a.png"));
        flushAndClear();

        // then
        List<Message> messages = messageRepository.findAll();
        assertEquals(1, messages.size());
        assertEquals("안녕하세요", messages.get(0).getContent());
        assertEquals(author.getId(), messages.get(0).getAuthor().getId());
        BinaryContent attachment = messages.get(0).getAttachments().get(0);
        try (InputStream file = storage.get(attachment.getId())) {
            assertArrayEquals(bytes, file.readAllBytes());
        }
    }

    @Test
    @DisplayName("존재하지 않는 채널에는 메시지를 생성할 수 없다")
    void create_message_channel_not_found_fail() throws Exception {
        // when
        mvc.perform(multipart("/api/messages").file(createRequestPart(UUID.randomUUID())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));

        // then
        assertEquals(0, messageRepository.count());
    }

    @Test
    @DisplayName("메시지를 수정하면 내용이 바뀐다")
    void update_message_success() throws Exception {
        // given
        Message message = saveMessage("기존 내용", 1);

        // when
        mvc.perform(patch("/api/messages/{messageId}", message.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new MessageDto.UpdateRequest("새 내용"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("새 내용"))
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
        flushAndClear();

        // then
        assertEquals("새 내용", messageRepository.findById(message.getId()).orElseThrow().getContent());
    }

    @Test
    @DisplayName("존재하지 않는 메시지는 수정할 수 없다")
    void update_message_not_found_fail() throws Exception {
        mvc.perform(patch("/api/messages/{messageId}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new MessageDto.UpdateRequest("새 내용"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test
    @DisplayName("메시지를 삭제하면 첨부파일 정보도 함께 삭제된다")
    void delete_message_success() throws Exception {
        // given
        Message message = saveMessage("안녕하세요", 1);

        // when
        mvc.perform(delete("/api/messages/{messageId}", message.getId()))
                .andExpect(status().isNoContent());
        flushAndClear();

        // then
        assertFalse(messageRepository.existsById(message.getId()));
        assertFalse(binaryContentRepository.existsById(message.getAttachments().get(0).getId()));
    }

    @Test
    @DisplayName("존재하지 않는 메시지는 삭제할 수 없다")
    void delete_message_not_found_fail() throws Exception {
        mvc.perform(delete("/api/messages/{messageId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test
    @DisplayName("응답받은 다음 커서로 이어서 조회하면 나머지 메시지가 최신순으로 나온다")
    void get_messages_by_cursor_success() throws Exception {
        // given
        saveMessage("첫 번째", 1);
        saveMessage("두 번째", 2);
        saveMessage("세 번째", 3);

        // when, then
        String firstPage = mvc.perform(get("/api/messages")
                        .param("channelId", channel.getId().toString())
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].content").value("세 번째"))
                .andExpect(jsonPath("$.content[1].content").value("두 번째"))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andReturn().getResponse().getContentAsString();
        String nextCursor = mapper.readTree(firstPage).get("nextCursor").asString();

        mvc.perform(get("/api/messages")
                        .param("channelId", channel.getId().toString())
                        .param("size", "2")
                        .param("cursor", nextCursor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].content").value("첫 번째"))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()));
    }

    @Test
    @DisplayName("존재하지 않는 채널의 메시지 목록은 조회할 수 없다")
    void get_messages_channel_not_found_fail() throws Exception {
        mvc.perform(get("/api/messages").param("channelId", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }

    private MockMultipartFile createRequestPart(UUID channelId) {
        return new MockMultipartFile("messageCreateRequest", null, MediaType.APPLICATION_JSON_VALUE,
                mapper.writeValueAsBytes(new MessageDto.CreateRequest("안녕하세요", channelId, author.getId())));
    }

    private Message saveMessage(String content, long seconds) {
        Message message = new Message();
        message.setContent(content);
        message.setChannel(channel);
        message.setAuthor(author);
        message.getAttachments().add(new BinaryContent("a.png", 1L, MediaType.IMAGE_PNG_VALUE));
        entityManager.persist(message);
        entityManager.flush();
        // 저장할 때 Auditing이 createdAt을 현재 시각으로 채우므로, 순서를 고정하려면 저장한 뒤 SQL로 바꿔야 한다
        entityManager.createNativeQuery("UPDATE messages SET created_at = :createdAt WHERE id = :id")
                .setParameter("createdAt", Instant.parse("2026-01-01T00:00:00Z").plusSeconds(seconds))
                .setParameter("id", message.getId())
                .executeUpdate();
        entityManager.clear();
        return message;
    }

    // 준비한 데이터나 요청 결과를 DB에 반영하고, 메모리에 남은 객체가 아닌 DB의 값을 읽도록 비운다
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
