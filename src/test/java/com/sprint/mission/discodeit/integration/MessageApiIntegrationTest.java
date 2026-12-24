package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;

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

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 실제 Spring 컨텍스트와 H2 인메모리 DB를 사용해 메시지 API 전체 흐름을 검증합니다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("메시지 API 통합 테스트")
class MessageApiIntegrationTest {

    @Autowired
    private BinaryContentRepository files;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChannelRepository channelRepository;

    @Autowired
    private MessageRepository messageRepository;

    private User author;
    private Channel channel;

    @BeforeEach
    void setUp() {
        author = userRepository.saveAndFlush(new User("mina", "mina@example.org", "hash", null));
        channel = channelRepository.saveAndFlush(new Channel("general", "일반 채널"));
    }

    /** 본문이 유효해도 첨부파일의 필수 정보가 빠지면 요청을 거절합니다. */
    @Test
    @DisplayName("첨부파일의 MIME 타입이 없으면 메시지와 파일을 저장하지 않는다")
    void createMessage_rejectsMissingAttachmentType() throws Exception {
        // Given - 파일명과 내용은 있지만 MIME 타입은 없다.
        MockMultipartFile attachment = new MockMultipartFile("attachments", "a.png", null, new byte[]{1});

        // When & Then - 실제 파일 DTO 검증 결과를 필드별 오류 응답으로 확인한다.
        mockMvc.perform(multipart("/api/messages").file(attachment)
                        .file(jsonPart("messageCreateRequest", """
                                {"channelId":"%s","authorId":"%s","content":"안녕"}
                                """.formatted(channel.getId(), author.getId()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.contentType").value("파일 타입은 필수입니다."));

        assertThat(messageRepository.count()).isZero();
        assertThat(files.count()).isZero();
    }

    /** 정상 첨부파일은 본문 없이도 메시지에 연결할 수 있습니다. */
    @Test
    @DisplayName("유효한 첨부파일을 보내면 파일 메타데이터가 응답에 포함된다")
    void createMessage_acceptsValidAttachment() throws Exception {
        // Given - 유효한 파일 이름, MIME 타입과 데이터를 준비한다.
        MockMultipartFile attachment = new MockMultipartFile("attachments", "a.txt", "text/plain", new byte[]{65});

        // When & Then - 검증에 성공한 파일이 메시지와 함께 저장된다.
        mockMvc.perform(multipart("/api/messages").file(attachment)
                        .file(jsonPart("messageCreateRequest", """
                                {"channelId":"%s","authorId":"%s"}
                                """.formatted(channel.getId(), author.getId()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.attachments[0].fileName").value("a.txt"));

        assertThat(files.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("메시지를 생성하면 DB에 저장되고 201과 메시지 JSON을 반환한다")
    void createMessage_persistsAndReturnsCreated() throws Exception {
        mockMvc.perform(multipart("/api/messages")
                        .file(jsonPart("messageCreateRequest", """
                                {"channelId":"%s","authorId":"%s","content":"안녕"}
                                """.formatted(channel.getId(), author.getId()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.channelId").value(channel.getId().toString()))
                .andExpect(jsonPath("$.author.id").value(author.getId().toString()))
                .andExpect(jsonPath("$.content").value("안녕"));

        assertThat(messageRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("channelId가 없으면 메시지 생성에 실패하고 400을 반환한다")
    void createMessage_rejectsMissingChannelId() throws Exception {
        mockMvc.perform(multipart("/api/messages")
                        .file(jsonPart("messageCreateRequest", """
                                {"authorId":"%s","content":"안녕"}
                                """.formatted(author.getId()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.channelId").value("채널 ID는 필수입니다."));

        assertThat(messageRepository.count()).isZero();
    }

    @Test
    @DisplayName("채널의 메시지 목록을 조회하면 200과 페이지 JSON을 반환한다")
    void findAllByChannelId_returnsMessages() throws Exception {
        // Given
        messageRepository.saveAndFlush(new Message("첫 메시지", author, channel, List.of()));
        messageRepository.saveAndFlush(new Message("둘째 메시지", author, channel, List.of()));

        // When & Then
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channel.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    @Test
    @DisplayName("channelId 없이 메시지 목록을 조회하면 400을 반환한다")
    void findAllByChannelId_rejectsMissingChannelId() throws Exception {
        mockMvc.perform(get("/api/messages"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("메시지를 수정하면 DB에 반영되고 200과 수정된 JSON을 반환한다")
    void updateMessage_updatesAndReturnsOk() throws Exception {
        // Given
        Message saved = messageRepository.saveAndFlush(new Message("원본", author, channel, List.of()));

        // When & Then
        mockMvc.perform(patch("/api/messages/{messageId}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent":"수정됨"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId().toString()))
                .andExpect(jsonPath("$.content").value("수정됨"));

        assertThat(messageRepository.findById(saved.getId()).orElseThrow().getContent())
                .isEqualTo("수정됨");
    }

    @Test
    @DisplayName("존재하지 않는 메시지를 수정하면 404를 반환한다")
    void updateMessage_returnsNotFound() throws Exception {
        UUID missingId = UUID.randomUUID();

        mockMvc.perform(patch("/api/messages/{messageId}", missingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent":"수정됨"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test
    @DisplayName("메시지를 삭제하면 DB에서 제거되고 204를 반환한다")
    void deleteMessage_deletesAndReturnsNoContent() throws Exception {
        // Given
        Message saved = messageRepository.saveAndFlush(new Message("삭제 대상", author, channel, List.of()));

        // When & Then
        mockMvc.perform(delete("/api/messages/{messageId}", saved.getId()))
                .andExpect(status().isNoContent());

        assertThat(messageRepository.existsById(saved.getId())).isFalse();
    }

    @Test
    @DisplayName("존재하지 않는 메시지를 삭제하면 404를 반환한다")
    void deleteMessage_returnsNotFound() throws Exception {
        UUID missingId = UUID.randomUUID();

        mockMvc.perform(delete("/api/messages/{messageId}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DELETE_MESSAGE_NOT_FOUND"));
    }

    private MockMultipartFile jsonPart(String name, String json) {
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
                json.getBytes(StandardCharsets.UTF_8));
    }
}
