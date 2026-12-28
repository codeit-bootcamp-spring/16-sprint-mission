package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;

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

import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MessageIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private ChannelRepository channelRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private User author;
    private Channel channel;

    @BeforeEach
    void setUp() {
        author = userRepository.saveAndFlush(
                new User("user1234", "1234", "user1234@example.com")
        );

        channel = channelRepository.saveAndFlush(
                new Channel(
                        ChannelType.PUBLIC,
                        "일반 채널",
                        "공개 채널입니다."
                )
        );
    }

    @Test
    @DisplayName("메시지 생성 성공 및 데이터베이스 저장 확인")
    void createMessageSuccess() throws Exception {
        // given
        UUID channelId = channel.getId();
        UUID authorId = author.getId();

        MessageCreateRequest request = MessageCreateRequest.builder()
                .content("안녕하세요!")
                .channelId(channelId)
                .authorId(authorId)
                .build();

        MockMultipartFile requestPart = new MockMultipartFile(
                "messageCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        // when
        mockMvc.perform(multipart("/api/messages")
                        .file(requestPart))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("안녕하세요!"))
                .andExpect(jsonPath("$.channelId").value(channelId.toString()))
                .andExpect(jsonPath("$.author.id").value(authorId.toString()))
                .andExpect(jsonPath("$.attachments.length()").value(0));

        // then
        entityManager.flush();
        entityManager.clear();

        List<Message> messages =
                messageRepository.findByChannelId(channelId);

        assertEquals(1, messages.size());

        Message savedMessage = messages.get(0);

        assertNotNull(savedMessage.getId());
        assertEquals("안녕하세요!", savedMessage.getContent());
        assertEquals(channelId, savedMessage.getChannel().getId());
        assertEquals(authorId, savedMessage.getAuthor().getId());
        assertTrue(savedMessage.getAttachments().isEmpty());
    }

    @Test
    @DisplayName("존재하지 않는 작성자로 메시지 생성 실패")
    void createMessageFail() throws Exception {
        // given
        UUID channelId = channel.getId();

        MessageCreateRequest request = MessageCreateRequest.builder()
                .content("안녕하세요!")
                .channelId(channelId)
                .authorId(UUID.randomUUID())
                .build();

        MockMultipartFile requestPart = new MockMultipartFile(
                "messageCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        // when
        mockMvc.perform(multipart("/api/messages")
                        .file(requestPart))
                .andExpect(status().isNotFound());

        // then
        assertTrue(messageRepository.findByChannelId(channelId).isEmpty());
    }

    @Test
    @DisplayName("메시지 수정 성공 및 데이터베이스 반영 확인")
    void updateMessageSuccess() throws Exception {
        // given
        Message message = messageRepository.saveAndFlush(
                new Message(
                        "기존 메시지입니다.",
                        channel,
                        author,
                        List.of()
                )
        );

        UUID messageId = message.getId();

        MessageUpdateRequest request = MessageUpdateRequest.builder()
                .newContent("수정된 메시지입니다.")
                .build();

        // when
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.content").value("수정된 메시지입니다."));

        // then
        entityManager.flush();
        entityManager.clear();

        Message updatedMessage = messageRepository.findById(messageId)
                .orElseThrow();

        assertEquals("수정된 메시지입니다.", updatedMessage.getContent());
    }

    @Test
    @DisplayName("존재하지 않는 메시지 수정 실패")
    void updateMessageFail() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();

        MessageUpdateRequest request = MessageUpdateRequest.builder()
                .newContent("수정된 메시지입니다.")
                .build();

        // when & then
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("메시지 삭제 성공 및 데이터베이스 삭제 확인")
    void deleteMessageSuccess() throws Exception {
        // given
        Message message = messageRepository.saveAndFlush(
                new Message(
                        "삭제할 메시지입니다.",
                        channel,
                        author,
                        List.of()
                )
        );

        UUID messageId = message.getId();

        // when
        mockMvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNoContent());

        // then
        entityManager.flush();
        entityManager.clear();

        assertFalse(messageRepository.existsById(messageId));
    }

    @Test
    @DisplayName("존재하지 않는 메시지 삭제 실패")
    void deleteMessageFail() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();

        // when & then
        mockMvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("페이징을 이용한 채널 메시지 목록 조회 성공")
    void findAllChannelMessagesSuccess() throws Exception {
        // given
        UUID channelId = channel.getId();

        messageRepository.saveAndFlush(
                new Message("첫 번째 메시지", channel, author, List.of())
        );

        messageRepository.saveAndFlush(
                new Message("두 번째 메시지", channel, author, List.of())
        );

        // when & then
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channelId.toString())
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].channelId").value(channelId.toString()))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.nextCursor").exists());
    }

    @Test
    @DisplayName("커서 이전에 메시지가 없으면 빈 목록 반환")
    void findAllChannelMessagesWithCursorEmpty() throws Exception {
        // given
        UUID channelId = channel.getId();

        messageRepository.saveAndFlush(
                new Message("안녕하세요!", channel, author, List.of())
        );

        Instant cursor = Instant.EPOCH;

        // when & then
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channelId.toString())
                        .param("cursor", cursor.toString())
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("존재하지 않는 채널의 메시지 목록 조회 실패")
    void findAllChannelMessagesFail() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        // when & then
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channelId.toString()))
                .andExpect(status().isNotFound());
    }
}
