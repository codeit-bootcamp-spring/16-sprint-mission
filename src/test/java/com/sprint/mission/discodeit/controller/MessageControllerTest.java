package com.sprint.mission.discodeit.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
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
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(MessageController.class)
@Import({ErrorCodeStatusMapper.class})
@ActiveProfiles("test")
class MessageControllerTest {

  @Autowired
  private MockMvc mockMvc;
  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private MessageService messageService;

  @Test
  @DisplayName("메시지 생성 성공 - 201")
  void create_success() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    MessageCreateRequest request =
        new MessageCreateRequest("안녕하세요", channelId, UUID.randomUUID());
    MockMultipartFile attachment =
        new MockMultipartFile("attachments", "a.txt", "text/plain", "file".getBytes());
    given(messageService.create(any(MessageCreateRequest.class), anyList()))
        .willReturn(messageDto(UUID.randomUUID(), channelId, "안녕하세요"));

    // when & then
    mockMvc.perform(multipart("/api/messages")
            .file(jsonPart("messageCreateRequest", request))
            .file(attachment))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.content").value("안녕하세요"))
        .andExpect(jsonPath("$.channelId").value(channelId.toString()));
  }

  @Test
  @DisplayName("메시지 생성 실패 - 존재하지 않는 채널이면 404")
  void create_fail_channelNotFound() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    MessageCreateRequest request =
        new MessageCreateRequest("안녕하세요", channelId, UUID.randomUUID());
    given(messageService.create(any(MessageCreateRequest.class), anyList()))
        .willThrow(new ChannelNotFoundException(channelId));

    // when & then
    mockMvc.perform(multipart("/api/messages")
            .file(jsonPart("messageCreateRequest", request)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
  }

  @Test
  @DisplayName("메시지 생성 실패 - 채널 ID가 없으면 400")
  void create_fail_validation() throws Exception {
    // given
    MessageCreateRequest request = new MessageCreateRequest("안녕하세요", null, UUID.randomUUID());

    // when & then
    mockMvc.perform(multipart("/api/messages")
            .file(jsonPart("messageCreateRequest", request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
        .andExpect(jsonPath("$.details.channelId").value("채널 ID는 필수입니다."));
  }

  @Test
  @DisplayName("메시지 수정 성공 - 200")
  void update_success() throws Exception {
    // given
    UUID messageId = UUID.randomUUID();
    given(messageService.update(eq(messageId), any(MessageUpdateRequest.class)))
        .willReturn(messageDto(messageId, UUID.randomUUID(), "새 내용"));

    // when & then
    mockMvc.perform(patch("/api/messages/{messageId}", messageId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(new MessageUpdateRequest("새 내용"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").value("새 내용"));
  }

  @Test
  @DisplayName("메시지 수정 실패 - 존재하지 않는 메시지면 404")
  void update_fail_messageNotFound() throws Exception {
    // given
    UUID messageId = UUID.randomUUID();
    given(messageService.update(eq(messageId), any(MessageUpdateRequest.class)))
        .willThrow(new MessageNotFoundException(messageId));

    // when & then
    mockMvc.perform(patch("/api/messages/{messageId}", messageId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(new MessageUpdateRequest("새 내용"))))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
  }

  @Test
  @DisplayName("메시지 삭제 성공 - 204")
  void delete_success() throws Exception {
    // given
    UUID messageId = UUID.randomUUID();

    // when & then
    mockMvc.perform(delete("/api/messages/{messageId}", messageId))
        .andExpect(status().isNoContent());
    then(messageService).should().delete(messageId);
  }

  @Test
  @DisplayName("메시지 삭제 실패 - 존재하지 않는 메시지면 404")
  void delete_fail_messageNotFound() throws Exception {
    // given
    UUID messageId = UUID.randomUUID();
    willThrow(new MessageNotFoundException(messageId)).given(messageService).delete(messageId);

    // when & then
    mockMvc.perform(delete("/api/messages/{messageId}", messageId))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
  }

  @Test
  @DisplayName("채널의 메시지 목록 조회 성공 - 페이지 정보도 함께 반환한다")
  void findAllByChannelId_success() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    MessageDto message = messageDto(UUID.randomUUID(), channelId, "안녕하세요");
    given(messageService.findAllByChannelId(eq(channelId), any(), any()))
        .willReturn(new PageResponse<>(List.of(message), message.createdAt(), 50, true, null));

    // when & then
    mockMvc.perform(get("/api/messages").param("channelId", channelId.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(1))
        .andExpect(jsonPath("$.content[0].content").value("안녕하세요"))
        .andExpect(jsonPath("$.nextCursor").exists())
        .andExpect(jsonPath("$.size").value(50))
        .andExpect(jsonPath("$.hasNext").value(true));
  }

  private MessageDto messageDto(UUID id, UUID channelId, String content) {
    return new MessageDto(id, Instant.now(), null, content, channelId, null, List.of());
  }

  // multipart 요청 안에 JSON을 넣을 때 사용
  private MockMultipartFile jsonPart(String name, Object value) {
    return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
        objectMapper.writeValueAsBytes(value));
  }
}
