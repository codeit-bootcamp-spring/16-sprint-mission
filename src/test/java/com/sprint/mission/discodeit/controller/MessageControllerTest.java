package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.validation.ContentValidator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MessageController.class)
@ActiveProfiles("test")
public class MessageControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @MockitoBean
    private MessageService messageService;

    @MockitoBean
    private ContentValidator validator;

    private final UUID messageId = UUID.randomUUID();
    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private final Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    @DisplayName("첨부파일이 있을 경우 순서대로 전달하고 메시지 생성 성공")
    void send_message_with_attachments_success_test() throws Exception {
        // given
        MockMultipartFile imagePart = new MockMultipartFile("attachments", "a.png",
                MediaType.IMAGE_PNG_VALUE, new byte[]{1});
        MockMultipartFile textPart = new MockMultipartFile("attachments", "b.txt",
                MediaType.TEXT_PLAIN_VALUE, new byte[]{2, 3});
        BinaryContentDto.Request image =
                new BinaryContentDto.Request("a.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1}, 1L);
        BinaryContentDto.Request text =
                new BinaryContentDto.Request("b.txt", MediaType.TEXT_PLAIN_VALUE, new byte[]{2, 3}, 2L);
        given(validator.validate(imagePart)).willReturn(image);
        given(validator.validate(textPart)).willReturn(text);
        given(messageService.create(any(MessageDto.CreateRequest.class), eq(List.of(image, text))))
                .willReturn(createResponse("안녕하세요", createdAt));

        // when, then
        mvc.perform(multipart("/api/messages")
                        .file(createRequestPart("안녕하세요"))
                        .file(imagePart)
                        .file(textPart))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.content").value("안녕하세요"))
                .andExpect(jsonPath("$.channelId").value(channelId.toString()))
                .andExpect(jsonPath("$.author.id").value(authorId.toString()))
                .andExpect(jsonPath("$.attachments[0].fileName").value("a.png"));

        ArgumentCaptor<MessageDto.CreateRequest> captor = ArgumentCaptor.forClass(MessageDto.CreateRequest.class);
        verify(messageService).create(captor.capture(), any());
        assertEquals("안녕하세요", captor.getValue().getContent());
        assertEquals(channelId, captor.getValue().getChannelId());
        assertEquals(authorId, captor.getValue().getAuthorId());
    }

    @Test
    @DisplayName("첨부파일이 없을 경우 메시지 생성 성공")
    void send_message_without_attachments_success_test() throws Exception {
        // given
        given(messageService.create(any(MessageDto.CreateRequest.class), eq(List.of())))
                .willReturn(createResponse("안녕하세요", createdAt));

        // when, then
        mvc.perform(multipart("/api/messages").file(createRequestPart("안녕하세요")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(messageId.toString()));
        verifyNoInteractions(validator);
    }

    @Test
    @DisplayName("내용이 비어 있을 경우 메시지 생성 실패")
    void send_message_blank_content_fail_test() throws Exception {
        // when, then
        mvc.perform(multipart("/api/messages").file(createRequestPart(" ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.content").exists());
        verifyNoInteractions(messageService);
    }

    @Test
    @DisplayName("해당 id의 채널이 존재하지 않을 경우 메시지 생성 실패")
    void send_message_channel_not_found_fail_test() throws Exception {
        // given
        given(messageService.create(any(MessageDto.CreateRequest.class), any()))
                .willThrow(new ChannelNotFoundException(Map.of("channelId", channelId)));

        // when, then
        mvc.perform(multipart("/api/messages").file(createRequestPart("안녕하세요")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }

    @Test
    @DisplayName("다음 페이지가 있을 경우 마지막 메시지의 시각을 다음 커서로 반환")
    void get_messages_has_next_success_test() throws Exception {
        // given
        Instant cursor = createdAt.plusSeconds(10);
        Pageable pageable = PageRequest.of(0, 2);
        given(messageService.findMessagesByCursor(channelId, cursor, pageable)).willReturn(new SliceImpl<>(
                List.of(createResponse("두 번째", createdAt.plusSeconds(2)),
                        createResponse("첫 번째", createdAt.plusSeconds(1))), pageable, true));

        // when, then
        mvc.perform(get("/api/messages")
                        .param("channelId", channelId.toString())
                        .param("cursor", cursor.toString())
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].content").value("두 번째"))
                .andExpect(jsonPath("$.content[1].content").value("첫 번째"))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.nextCursor").value("2026-01-01T00:00:01Z"))
                .andExpect(jsonPath("$.size").value(2));
    }

    @Test
    @DisplayName("커서와 크기를 보내지 않으면 첫 50개를 조회하고, 다음 페이지가 없으면 다음 커서는 없음")
    void get_messages_last_page_success_test() throws Exception {
        // given
        Pageable defaultPageable = PageRequest.of(0, 50);
        given(messageService.findMessagesByCursor(channelId, null, defaultPageable)).willReturn(
                new SliceImpl<>(List.of(createResponse("첫 번째", createdAt)), defaultPageable, false));

        // when, then
        mvc.perform(get("/api/messages").param("channelId", channelId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()));
    }

    @Test
    @DisplayName("해당 id의 채널이 존재하지 않을 경우 메시지 목록 조회 실패")
    void get_messages_channel_not_found_fail_test() throws Exception {
        // given
        given(messageService.findMessagesByCursor(eq(channelId), any(), any()))
                .willThrow(new ChannelNotFoundException(Map.of("channelId", channelId)));

        // when, then
        mvc.perform(get("/api/messages").param("channelId", channelId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }

    @Test
    @DisplayName("메시지 수정 성공")
    void update_message_success_test() throws Exception {
        // given
        given(messageService.update(eq(messageId), any(MessageDto.UpdateRequest.class)))
                .willReturn(createResponse("새 내용", createdAt));

        // when, then
        mvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new MessageDto.UpdateRequest("새 내용"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.content").value("새 내용"));

        ArgumentCaptor<MessageDto.UpdateRequest> captor = ArgumentCaptor.forClass(MessageDto.UpdateRequest.class);
        verify(messageService).update(eq(messageId), captor.capture());
        assertEquals("새 내용", captor.getValue().getNewContent());
    }

    @Test
    @DisplayName("새 내용이 비어 있을 경우 메시지 수정 실패")
    void update_message_blank_content_fail_test() throws Exception {
        // when, then
        mvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new MessageDto.UpdateRequest(" "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.newContent").exists());
        verifyNoInteractions(messageService);
    }

    @Test
    @DisplayName("해당 id의 메시지가 존재하지 않을 경우 수정 실패")
    void update_message_not_found_fail_test() throws Exception {
        // given
        given(messageService.update(eq(messageId), any(MessageDto.UpdateRequest.class)))
                .willThrow(new MessageNotFoundException(Map.of("messageId", messageId)));

        // when, then
        mvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new MessageDto.UpdateRequest("새 내용"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test
    @DisplayName("메시지 삭제 성공")
    void delete_message_success_test() throws Exception {
        // when, then
        mvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(messageService).delete(messageId);
    }

    @Test
    @DisplayName("해당 id의 메시지가 존재하지 않을 경우 삭제 실패")
    void delete_message_not_found_fail_test() throws Exception {
        // given
        willThrow(new MessageNotFoundException(Map.of("messageId", messageId)))
                .given(messageService).delete(messageId);

        // when, then
        mvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    private MockMultipartFile createRequestPart(String content) {
        return new MockMultipartFile("messageCreateRequest", null, MediaType.APPLICATION_JSON_VALUE,
                mapper.writeValueAsBytes(new MessageDto.CreateRequest(content, channelId, authorId)));
    }

    private MessageDto.Response createResponse(String content, Instant createdAt) {
        return new MessageDto.Response(messageId, createdAt, null, content, channelId,
                new UserDto.Response(authorId, "user1", "user1@example.com", null, true),
                List.of(new BinaryContentDto.Response(UUID.randomUUID(), "a.png", 1L, MediaType.IMAGE_PNG_VALUE)));
    }
}
