package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.common.PageResponse;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageDto;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.service.MessageService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MessageController.class)
@ActiveProfiles("test")
class MessageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MessageService messageService;

    @Test
    @DisplayName("메시지 생성 성공")
    void createMessageSuccess() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();

        MessageCreateRequest request = MessageCreateRequest.builder()
                .content("안녕하세요!")
                .channelId(channelId)
                .authorId(authorId)
                .build();

        MessageDto messageDto = MessageDto.builder()
                .id(messageId)
                .content(request.content())
                .channelId(channelId)
                .attachments(List.of())
                .build();

        MockMultipartFile requestPart = new MockMultipartFile(
                "messageCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        when(messageService.createMessage(request, null))
                .thenReturn(messageDto);

        // when & then
        mockMvc.perform(multipart("/api/messages")
                        .file(requestPart))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.content").value("안녕하세요!"))
                .andExpect(jsonPath("$.channelId").value(channelId.toString()))
                .andExpect(jsonPath("$.attachments.length()").value(0));

        verify(messageService).createMessage(request, null);
    }

    @Test
    @DisplayName("작성자 ID가 없으면 메시지 생성 실패")
    void createMessageFail() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        MessageCreateRequest request = MessageCreateRequest.builder()
                .content("안녕하세요!")
                .channelId(channelId)
                .authorId(null)
                .build();

        MockMultipartFile requestPart = new MockMultipartFile(
                "messageCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        // when & then
        mockMvc.perform(multipart("/api/messages")
                        .file(requestPart))
                .andExpect(status().isBadRequest());

        verify(messageService, never()).createMessage(any(), any());
    }

    @Test
    @DisplayName("기본 페이징 설정으로 채널 메시지 목록 조회 성공")
    void findAllChannelMessagesSuccess() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();

        Pageable pageable = PageRequest.of(
                0,
                50,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        MessageDto messageDto = MessageDto.builder()
                .id(messageId)
                .content("안녕하세요!")
                .channelId(channelId)
                .build();

        PageResponse<MessageDto> pageResponse = PageResponse.<MessageDto>builder()
                .content(List.of(messageDto))
                .nextCursor(null)
                .size(50)
                .hasNext(false)
                .totalElements(null)
                .build();

        when(messageService.findAllMessagesByChannelId(channelId, null, pageable))
                .thenReturn(pageResponse);

        // when & then
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channelId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(messageId.toString()))
                .andExpect(jsonPath("$.content[0].content").value("안녕하세요!"))
                .andExpect(jsonPath("$.content[0].channelId").value(channelId.toString()))
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.hasNext").value(false));

        verify(messageService)
                .findAllMessagesByChannelId(channelId, null, pageable);
    }

    @Test
    @DisplayName("커서를 이용한 채널 메시지 목록 조회 성공")
    void findAllChannelMessagesWithCursorSuccess() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();

        Instant cursor = Instant.parse("2026-12-01T10:00:00Z");
        Instant nextCursor = Instant.parse("2026-12-01T09:00:00Z");

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        MessageDto messageDto = MessageDto.builder()
                .id(messageId)
                .createdAt(nextCursor)
                .content("이전 메시지입니다.")
                .channelId(channelId)
                .build();

        PageResponse<MessageDto> pageResponse = PageResponse.<MessageDto>builder()
                .content(List.of(messageDto))
                .nextCursor(nextCursor)
                .size(10)
                .hasNext(true)
                .totalElements(null)
                .build();

        when(messageService.findAllMessagesByChannelId(channelId, cursor, pageable))
                .thenReturn(pageResponse);

        // when & then
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channelId.toString())
                        .param("cursor", cursor.toString())
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(messageId.toString()))
                .andExpect(jsonPath("$.content[0].content").value("이전 메시지입니다."))
                .andExpect(jsonPath("$.nextCursor").value(nextCursor.toString()))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.hasNext").value(true));

        verify(messageService)
                .findAllMessagesByChannelId(channelId, cursor, pageable);
    }

    @Test
    @DisplayName("존재하지 않는 채널의 메시지 목록 조회 실패")
    void findAllChannelMessagesFail() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        Pageable pageable = PageRequest.of(
                0,
                50,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        when(messageService.findAllMessagesByChannelId(channelId, null, pageable))
                .thenThrow(new ChannelNotFoundException(channelId));

        // when & then
        mockMvc.perform(get("/api/messages")
                        .param("channelId", channelId.toString()))
                .andExpect(status().isNotFound());

        verify(messageService)
                .findAllMessagesByChannelId(channelId, null, pageable);
    }

    @Test
    @DisplayName("메시지 수정 성공")
    void updateMessageSuccess() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        MessageUpdateRequest request = MessageUpdateRequest.builder()
                .newContent("수정된 메시지입니다.")
                .build();

        MessageDto messageDto = MessageDto.builder()
                .id(messageId)
                .content(request.newContent())
                .channelId(channelId)
                .build();

        when(messageService.updateMessage(messageId, request))
                .thenReturn(messageDto);

        // when & then
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.content").value("수정된 메시지입니다."))
                .andExpect(jsonPath("$.channelId").value(channelId.toString()));

        verify(messageService).updateMessage(messageId, request);
    }

    @Test
    @DisplayName("존재하지 않는 메시지 수정 실패")
    void updateMessageFail() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();

        MessageUpdateRequest request = MessageUpdateRequest.builder()
                .newContent("수정된 메시지입니다.")
                .build();

        when(messageService.updateMessage(messageId, request))
                .thenThrow(new MessageNotFoundException(messageId));

        // when & then
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        verify(messageService).updateMessage(messageId, request);
    }

    @Test
    @DisplayName("메시지 삭제 성공")
    void deleteMessageSuccess() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();

        // when & then
        mockMvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNoContent());

        verify(messageService).deleteMessage(messageId);
    }

    @Test
    @DisplayName("존재하지 않는 메시지 삭제 실패")
    void deleteMessageFail() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();

        doThrow(new MessageNotFoundException(messageId))
                .when(messageService).deleteMessage(messageId);

        // when & then
        mockMvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNotFound());

        verify(messageService).deleteMessage(messageId);
    }

    @Test
    void rejectInvalidMessageRequests() throws Exception {
        mockMvc.perform(patch("/api/messages/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details.fields[0]").value("newContent"));

        mockMvc.perform(patch("/api/messages/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        mockMvc.perform(delete("/api/messages/invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        mockMvc.perform(get("/api/messages"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        verifyNoInteractions(messageService);
    }

    @Test
    void returnErrorResponseForUnexpectedFailure() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new IllegalStateException()).when(messageService).deleteMessage(id);

        mockMvc.perform(delete("/api/messages/{id}", id))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.status").value(500));
    }
}
