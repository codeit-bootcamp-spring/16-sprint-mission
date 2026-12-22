package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.repository.MessageRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

class MessageIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private MessageRepository messageRepository;

    private UserDto author;
    private ChannelDto channel;

    @BeforeEach
    void setUp() {
        author = createUser("woody");
        channel = createPublicChannel("공지");
    }

    @Test
    @DisplayName("메시지 생성 성공: 첨부파일과 함께 저장된다")
    void create_success() throws Exception {
        MessageCreateRequest request =
                new MessageCreateRequest("안녕하세요", channel.id(), author.id());
        MockMultipartFile attachment =
                new MockMultipartFile("attachments", "file.txt", "text/plain", "file".getBytes());

        mockMvc.perform(multipart("/api/messages")
                        .file(jsonPart("messageCreateRequest", request))
                        .file(attachment))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("안녕하세요"))
                .andExpect(jsonPath("$.author.username").value("woody"))
                .andExpect(jsonPath("$.attachments[0].fileName").value("file.txt"));

        assertThat(messageRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("메시지 생성 실패: 존재하지 않는 채널이면 404를 반환한다")
    void create_channelNotFound_fail() throws Exception {
        MessageCreateRequest request =
                new MessageCreateRequest("안녕하세요", UUID.randomUUID(), author.id());

        mockMvc.perform(multipart("/api/messages").file(jsonPart("messageCreateRequest", request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));

        assertThat(messageRepository.count()).isZero();
    }

    @Test
    @DisplayName("메시지 수정 성공: 내용이 변경된다")
    void update_success() throws Exception {
        MessageDto message = createMessage("안녕하세요", channel.id(), author.id());

        mockMvc.perform(patch("/api/messages/{messageId}", message.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(new MessageUpdateRequest("반갑습니다"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(message.id().toString()))
                .andExpect(jsonPath("$.content").value("반갑습니다"));
    }

    @Test
    @DisplayName("메시지 수정 실패: 존재하지 않는 메시지면 404를 반환한다")
    void update_notFound_fail() throws Exception {
        mockMvc.perform(patch("/api/messages/{messageId}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(new MessageUpdateRequest("반갑습니다"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test
    @DisplayName("메시지 삭제 성공: 메시지가 삭제된다")
    void delete_success() throws Exception {
        MessageDto message = createMessage("안녕하세요", channel.id(), author.id());

        mockMvc.perform(delete("/api/messages/{messageId}", message.id()))
                .andExpect(status().isNoContent());

        assertThat(messageRepository.count()).isZero();
    }

    @Test
    @DisplayName("메시지 삭제 실패: 존재하지 않는 메시지면 404를 반환한다")
    void delete_notFound_fail() throws Exception {
        mockMvc.perform(delete("/api/messages/{messageId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test
    @DisplayName("메시지 목록 조회 성공: 페이지 크기만큼 반환하고 다음 페이지 여부를 알려준다")
    void findAllByChannelId_success() throws Exception {
        createMessage("첫 번째", channel.id(), author.id());
        createMessage("두 번째", channel.id(), author.id());
        createMessage("세 번째", channel.id(), author.id());

        mockMvc.perform(get("/api/messages")
                        .param("channelId", channel.id().toString())
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.nextCursor").isNotEmpty());
    }

    @Test
    @DisplayName("메시지 목록 조회: 메시지가 없으면 빈 페이지를 반환한다")
    void findAllByChannelId_empty() throws Exception {
        mockMvc.perform(get("/api/messages").param("channelId", channel.id().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }
}