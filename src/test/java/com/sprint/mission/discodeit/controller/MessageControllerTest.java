package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.cursor.MessageCursor;
import com.sprint.mission.discodeit.dto.request.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.exception.message.DeleteMessageNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageCursorMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.service.MessageService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MessageService, PageResponseMapper, MessageCursorMapper를 모의하여
 * 요청 바인딩, 검증, 상태 코드, JSON 응답을 검증합니다.
 */
@WebMvcTest(MessageController.class)
@ActiveProfiles("test")
@DisplayName("메시지 컨트롤러 슬라이스 테스트")
class MessageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MessageService messageService;

    @MockitoBean
    private PageResponseMapper pageResponseMapper;

    @MockitoBean
    private MessageCursorMapper messageCursorMapper;

    private final UUID messageId = UUID.randomUUID();
    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();

    @Test
    @DisplayName("메시지를 생성하면 201과 메시지 JSON을 반환한다")
    void createMessage_returnsCreated() throws Exception {
        // Given
        MessageCreateRequest request = new MessageCreateRequest("안녕", authorId, channelId);
        given(messageService.createMessage(eq(request), isNull()))
                .willReturn(sampleMessage("안녕"));

        // When & Then
        mockMvc.perform(multipart("/api/messages")
                        .file(jsonPart("messageCreateRequest", """
                                {"channelId":"%s","authorId":"%s","content":"안녕"}
                                """.formatted(channelId, authorId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.channelId").value(channelId.toString()))
                .andExpect(jsonPath("$.author.id").value(authorId.toString()))
                .andExpect(jsonPath("$.content").value("안녕"));
    }

    @Test
    @DisplayName("첨부파일과 함께 메시지를 생성하면 201과 메시지 JSON을 반환한다")
    void createMessage_withAttachments_returnsCreated() throws Exception {
        // Given
        MessageCreateRequest request = new MessageCreateRequest("파일 첨부", authorId, channelId);
        MockMultipartFile attachment = new MockMultipartFile(
                "attachments", "file.txt", MediaType.TEXT_PLAIN_VALUE, "hello".getBytes(StandardCharsets.UTF_8));
        given(messageService.createMessage(eq(request), anyList()))
                .willReturn(sampleMessage("파일 첨부"));

        // When & Then
        mockMvc.perform(multipart("/api/messages")
                        .file(jsonPart("messageCreateRequest", """
                                {"channelId":"%s","authorId":"%s","content":"파일 첨부"}
                                """.formatted(channelId, authorId)))
                        .file(attachment))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.content").value("파일 첨부"));
    }

    @Test
    @DisplayName("channelId가 없으면 400을 반환하고 서비스를 호출하지 않는다")
    void createMessage_rejectsMissingChannelId() throws Exception {
        mockMvc.perform(multipart("/api/messages")
                        .file(jsonPart("messageCreateRequest", """
                                {"authorId":"%s","content":"안녕"}
                                """.formatted(authorId))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.channelId").value("채널 ID는 필수입니다."));

        then(messageService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("채널의 메시지 목록을 조회하면 200과 페이지 JSON을 반환한다")
    void findAllByChannelId_returnsMessages() throws Exception {
        // Given
        MessageDto dto = sampleMessage("안녕");
        Slice<MessageDto> slice = new SliceImpl<>(List.of(dto));
        Instant nextTime = Instant.parse("2026-12-23T05:00:00Z");
        MessageCursor requestCursor = new MessageCursor(null, null);
        MessageCursor nextCursor = new MessageCursor(nextTime, messageId);
        Pageable expectedPageable = PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "createdAt"));
        PageResponse<MessageDto> pageResponse = new PageResponse<>(
                List.of(dto), nextCursor, 50, true, null
        );

        given(messageCursorMapper.toCursor(isNull(), isNull())).willReturn(requestCursor);
        given(messageService.findAllByChannelId(channelId, requestCursor, expectedPageable))
                .willReturn(slice);
        given(messageCursorMapper.toNextCursor(slice)).willReturn(nextCursor);
        given(pageResponseMapper.fromSlice(slice, nextCursor)).willReturn(pageResponse);

        // When & Then
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channelId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].content").value("안녕"))
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.nextCursor.createdAt").value(nextTime.toString()))
                .andExpect(jsonPath("$.nextCursor.id").value(messageId.toString()));
    }

    @Test
    @DisplayName("커서와 페이징 파라미터를 전달하면 그대로 바인딩하여 조회한다")
    void findAllByChannelId_withCursorAndPaging_bindsParameters() throws Exception {
        // Given
        Instant cursorTime = Instant.parse("2026-12-23T04:00:00Z");
        UUID cursorId = UUID.randomUUID();
        MessageCursor requestCursor = new MessageCursor(cursorTime, cursorId);
        Pageable expectedPageable = PageRequest.of(1, 20, Sort.by(Sort.Direction.ASC, "createdAt"));
        MessageDto dto = sampleMessage("다음 페이지");
        Slice<MessageDto> slice = new SliceImpl<>(List.of(dto));
        PageResponse<MessageDto> pageResponse = new PageResponse<>(
                List.of(dto), null, 20, false, null
        );

        given(messageCursorMapper.toCursor(cursorTime, cursorId)).willReturn(requestCursor);
        given(messageService.findAllByChannelId(channelId, requestCursor, expectedPageable))
                .willReturn(slice);
        given(messageCursorMapper.toNextCursor(slice)).willReturn(null);
        given(pageResponseMapper.fromSlice(slice, null)).willReturn(pageResponse);

        // When & Then
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channelId.toString())
                        .param("cursor", cursorTime.toString())
                        .param("cursorId", cursorId.toString())
                        .param("page", "1")
                        .param("size", "20")
                        .param("sort", "createdAt,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].content").value("다음 페이지"))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.nextCursor").doesNotExist());
    }

    @Test
    @DisplayName("channelId가 없으면 메시지 조회에 실패한다")
    void findAllByChannelId_rejectsMissingChannelId() throws Exception {
        mockMvc.perform(get("/api/messages"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        then(messageService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("size가 허용 범위를 벗어나면 400을 반환하고 서비스를 호출하지 않는다")
    void findAllByChannelId_rejectsOutOfRangeSize() throws Exception {
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channelId.toString())
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        then(messageService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("메시지를 수정하면 200과 수정된 JSON을 반환한다")
    void updateMessage_returnsUpdated() throws Exception {
        // Given
        given(messageService.updateMessage(
                messageId, new MessageUpdateRequest("수정됨")))
                .willReturn(sampleMessage("수정됨"));

        // When & Then
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent":"수정됨"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("수정됨"));
    }

    @Test
    @DisplayName("수정할 메시지 내용이 공백이면 400을 반환하고 서비스를 호출하지 않는다")
    void updateMessage_rejectsBlankContent() throws Exception {
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.newContent").value("메시지 내용은 필수입니다."));

        then(messageService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("없는 메시지를 수정하면 404를 반환한다")
    void updateMessage_returnsNotFound() throws Exception {
        // Given
        given(messageService.updateMessage(eq(messageId), any(MessageUpdateRequest.class)))
                .willThrow(new MessageNotFoundException(messageId));

        // When & Then
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent":"수정됨"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"))
                .andExpect(jsonPath("$.details.messageId").value(messageId.toString()));
    }

    @Test
    @DisplayName("메시지를 삭제하면 204를 반환한다")
    void deleteMessage_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNoContent());

        then(messageService).should().deleteMessage(messageId);
    }

    @Test
    @DisplayName("없는 메시지를 삭제하면 404를 반환한다")
    void deleteMessage_returnsNotFound() throws Exception {
        // Given
        willThrow(new DeleteMessageNotFoundException(messageId))
                .given(messageService).deleteMessage(messageId);

        // When & Then
        mockMvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DELETE_MESSAGE_NOT_FOUND"))
                .andExpect(jsonPath("$.details.messageId").value(messageId.toString()));
    }

    private MessageDto sampleMessage(String content) {
        Instant now = Instant.now();
        UserDto author = new UserDto(authorId, "tester", "test@example.com", null, true);
        return new MessageDto(messageId, now, now, content, channelId, author, List.of());
    }

    private MockMultipartFile jsonPart(String name, String json) {
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
                json.getBytes(StandardCharsets.UTF_8));
    }
}