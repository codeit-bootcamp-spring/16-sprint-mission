package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.service.MessageService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Pageable;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MessageController.class)
@ActiveProfiles("test")
class MessageControllerTest {

    private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    MessageService messageService;

    private MockMultipartFile messageCreatePart(String content, UUID channelId, UUID authorId) {
        String json = """
                {"content": "%s", "channelId": "%s", "authorId": "%s"}
                """.formatted(content, channelId, authorId);
        return new MockMultipartFile("messageCreateRequest", "",
                MediaType.APPLICATION_JSON_VALUE, json.getBytes(StandardCharsets.UTF_8));
    }

    private MessageDto messageDto(UUID messageId, UUID channelId, String content,
                                  List<BinaryContentDto> attachments) {
        UserDto author = new UserDto(UUID.randomUUID(), "tester", "test@test.com", null, true);
        return new MessageDto(messageId, CREATED_AT, CREATED_AT, content, channelId,
                author, attachments);
    }

    @Test
    @DisplayName("메세지 생성 성공 테스트 - 첨부파일 포함 201")
    void createMessageSuccess() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        MockMultipartFile attachment = new MockMultipartFile(
                "attachments", "memo.txt", MediaType.TEXT_PLAIN_VALUE, "text".getBytes());
        BinaryContentDto attachmentDto =
                new BinaryContentDto(UUID.randomUUID(), "memo.txt", 4L, "text/plain");
        when(messageService.create(any(MessageCreateRequest.class), any()))
                .thenReturn(messageDto(messageId, channelId, "hello", List.of(attachmentDto)));

        // when, then
        mockMvc.perform(multipart("/api/messages")
                        .file(messageCreatePart("hello", channelId, UUID.randomUUID()))
                        .file(attachment))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.content").value("hello"))
                .andExpect(jsonPath("$.author.username").value("tester"))
                .andExpect(jsonPath("$.attachments[0].fileName").value("memo.txt"));
    }

    @Test
    @DisplayName("메세지 생성 실패 테스트 - 채널이 없음 404")
    void createMessageFailByChannelNotFound() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();
        when(messageService.create(any(MessageCreateRequest.class), any()))
                .thenThrow(new ChannelNotFoundException(channelId));

        // when, then
        mockMvc.perform(multipart("/api/messages")
                        .file(messageCreatePart("hello", channelId, UUID.randomUUID())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"))
                .andExpect(jsonPath("$.details.channelId").value(channelId.toString()));
    }

    @Test
    @DisplayName("메세지 수정 성공 테스트 - 200")
    void updateMessageSuccess() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();
        when(messageService.update(eq(messageId), any(MessageUpdateRequest.class)))
                .thenReturn(messageDto(messageId, UUID.randomUUID(), "updated", List.of()));

        // when, then
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent": "updated"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("updated"));
    }

    @Test
    @DisplayName("메세지 수정 실패 테스트 - 내용이 비어 있음 400")
    void updateMessageFailByValidation() throws Exception {
        // when, then
        mockMvc.perform(patch("/api/messages/{messageId}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.details.newContent").exists());

        verifyNoInteractions(messageService);
    }

    @Test
    @DisplayName("메세지 수정 실패 테스트 - 해당 메세지가 없음 404")
    void updateMessageFailByNotFound() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();
        when(messageService.update(eq(messageId), any(MessageUpdateRequest.class)))
                .thenThrow(new MessageNotFoundException(messageId));

        // when, then
        mockMvc.perform(patch("/api/messages/{messageId}", messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent": "updated"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test
    @DisplayName("메세지 삭제 성공 테스트 - 204")
    void deleteMessageSuccess() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();

        // when, then
        mockMvc.perform(delete("/api/messages/{messageId}", messageId))
                .andExpect(status().isNoContent());

        verify(messageService).delete(messageId);
    }

    @Test
    @DisplayName("채널별 메세지 목록 조회 성공 테스트 - 커서 없이 최신순 50개 요청")
    void findAllByChannelIdSuccess() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();
        MessageDto message = messageDto(UUID.randomUUID(), channelId, "hello", List.of());
        when(messageService.findAllByChannelId(eq(channelId), isNull(), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(message), CREATED_AT, 50, true, null));

        // when, then
        mockMvc.perform(get("/api/messages").param("channelId", channelId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].content").value("hello"))
                .andExpect(jsonPath("$.nextCursor").value("2026-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.hasNext").value(true));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(messageService)
                .findAllByChannelId(eq(channelId), isNull(), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(50);
        assertThat(pageableCaptor.getValue().getSort())
                .isEqualTo(Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}