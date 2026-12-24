package com.sprint.mission.discodeit.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.exception.ErrorCodeStatusMapper;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.service.MessageService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(MessageController.class)
@Import({ErrorCodeStatusMapper.class})
@EnableSpringDataWebSupport // 컨트롤러의 Pageable 파라미터 처리에 필요
@ActiveProfiles("test")
class MessageControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private MessageService messageService;

    private final UUID messageId = UUID.randomUUID();
    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private final Instant createdAt = Instant.parse("2025-01-01T00:00:00Z");

    @Test
    @DisplayName("메시지 생성 성공: 201과 생성된 메시지를 반환한다")
    void create_success() throws Exception {
        // given
        MessageCreateRequest request = new MessageCreateRequest("안녕하세요", channelId, authorId);
        MockMultipartFile attachment =
                new MockMultipartFile("attachments", "file.txt", "text/plain", "file".getBytes());
        given(messageService.create(eq(request), argThat(files -> files.size() == 1)))
                .willReturn(new MessageDto(messageId, createdAt, null, "안녕하세요", channelId, null,
                        List.of(new BinaryContentDto(UUID.randomUUID(), "file.txt", 4L, "text/plain"))));

        // when & then
        mockMvc.perform(multipart("/api/messages")
                        .file(jsonPart("messageCreateRequest", request))
                        .file(attachment))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.content").value("안녕하세요"))
                .andExpect(jsonPath("$.attachments[0].fileName").value("file.txt"));
    }

    @Test
    @DisplayName("메시지 생성 실패: 채널 ID가 없으면 400과 필드 오류를 반환한다")
    void create_withoutChannelId_fail() throws Exception {
        // given
        MessageCreateRequest request = new MessageCreateRequest("안녕하세요", null, authorId);

        // when & then
        mockMvc.perform(multipart("/api/messages").file(jsonPart("messageCreateRequest", request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details.channelId").value("채널 ID는 필수입니다."));
        then(messageService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("메시지 생성 실패: 존재하지 않는 채널이면 404를 반환한다")
    void create_channelNotFound_fail() throws Exception {
        // given
        MessageCreateRequest request = new MessageCreateRequest("안녕하세요", channelId, authorId);
        given(messageService.create(any(), any())).willThrow(new ChannelNotFoundException(channelId));

        // when & then
        mockMvc.perform(multipart("/api/messages").file(jsonPart("messageCreateRequest", request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }

    @Test
    @DisplayName("메시지 수정 성공: 200과 수정된 메시지를 반환한다")
    void update_success() throws Exception {
        // given
        MessageUpdateRequest request = new MessageUpdateRequest("반갑습니다");
        given(messageService.update(messageId, request)).willReturn(messageDto("반갑습니다"));

        // when & then
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("반갑습니다"));
    }

    @Test
    @DisplayName("메시지 수정 실패: 존재하지 않는 메시지면 404를 반환한다")
    void update_notFound_fail() throws Exception {
        // given
        MessageUpdateRequest request = new MessageUpdateRequest("반갑습니다");
        given(messageService.update(messageId, request))
                .willThrow(new MessageNotFoundException(messageId));

        // when & then
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"))
                .andExpect(jsonPath("$.details.messageId").value(messageId.toString()));
    }

    @Test
    @DisplayName("메시지 삭제 성공: 204를 반환한다")
    void delete_success() throws Exception {
        mockMvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNoContent());
        then(messageService).should().delete(messageId);
    }

    @Test
    @DisplayName("메시지 삭제 실패: 존재하지 않는 메시지면 404를 반환한다")
    void delete_notFound_fail() throws Exception {
        // given
        willThrow(new MessageNotFoundException(messageId)).given(messageService).delete(messageId);

        // when & then
        mockMvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test
    @DisplayName("메시지 목록 조회 성공: 200과 커서 페이지를 반환한다")
    void findAllByChannelId_success() throws Exception {
        // given
        given(messageService.findAllByChannelId(eq(channelId), eq(createdAt), any(Pageable.class)))
                .willReturn(new PageResponse<>(List.of(messageDto("안녕하세요")), createdAt, 50, true, null));

        // when & then
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channelId.toString())
                        .param("cursor", createdAt.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].content").value("안녕하세요"))
                .andExpect(jsonPath("$.nextCursor").value("2025-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    @DisplayName("메시지 목록 조회 실패: channelId가 없으면 400을 반환한다")
    void findAllByChannelId_withoutChannelId_fail() throws Exception {
        mockMvc.perform(get("/api/messages"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    private MessageDto messageDto(String content) {
        return new MessageDto(messageId, createdAt, null, content, channelId, null, List.of());
    }

    private MockMultipartFile jsonPart(String name, Object value) {
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(value));
    }
}