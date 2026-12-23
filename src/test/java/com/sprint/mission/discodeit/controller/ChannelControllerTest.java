package com.sprint.mission.discodeit.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.exception.ErrorCodeStatusMapper;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.service.ChannelService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(ChannelController.class)
@Import({ErrorCodeStatusMapper.class})
@ActiveProfiles("test")
class ChannelControllerTest {

  @Autowired
  private MockMvc mockMvc;
  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private ChannelService channelService;

  @Test
  @DisplayName("공개 채널 생성 성공 - 201")
  void createPublic_success() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    PublicChannelCreateRequest request = new PublicChannelCreateRequest("공지", "공지 채널");
    given(channelService.create(any(PublicChannelCreateRequest.class)))
        .willReturn(channelDto(channelId, ChannelType.PUBLIC, "공지"));

    // when & then
    mockMvc.perform(post("/api/channels/public")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(channelId.toString()))
        .andExpect(jsonPath("$.type").value("PUBLIC"))
        .andExpect(jsonPath("$.name").value("공지"));
  }

  @Test
  @DisplayName("공개 채널 생성 실패 - 이름이 비어 있으면 400")
  void createPublic_fail_validation() throws Exception {
    // given
    PublicChannelCreateRequest request = new PublicChannelCreateRequest("", null);

    // when & then
    mockMvc.perform(post("/api/channels/public")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
        .andExpect(jsonPath("$.details.name").value("채널 이름은 필수입니다."));
  }

  @Test
  @DisplayName("비공개 채널 생성 성공 - 201")
  void createPrivate_success() throws Exception {
    // given
    PrivateChannelCreateRequest request =
        new PrivateChannelCreateRequest(List.of(UUID.randomUUID(), UUID.randomUUID()));
    given(channelService.create(any(PrivateChannelCreateRequest.class)))
        .willReturn(channelDto(UUID.randomUUID(), ChannelType.PRIVATE, null));

    // when & then
    mockMvc.perform(post("/api/channels/private")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.type").value("PRIVATE"));
  }

  @Test
  @DisplayName("비공개 채널 생성 실패 - 참여자가 없으면 400")
  void createPrivate_fail_validation() throws Exception {
    // given
    PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of());

    // when & then
    mockMvc.perform(post("/api/channels/private")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
  }

  @Test
  @DisplayName("채널 수정 성공 - 200")
  void update_success() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("새 이름", "새 설명");
    given(channelService.update(eq(channelId), any(PublicChannelUpdateRequest.class)))
        .willReturn(channelDto(channelId, ChannelType.PUBLIC, "새 이름"));

    // when & then
    mockMvc.perform(patch("/api/channels/{channelId}", channelId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("새 이름"));
  }

  @Test
  @DisplayName("채널 수정 실패 - 비공개 채널이면 400")
  void update_fail_privateChannel() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("새 이름", "새 설명");
    given(channelService.update(eq(channelId), any(PublicChannelUpdateRequest.class)))
        .willThrow(new PrivateChannelUpdateException(channelId));

    // when & then
    mockMvc.perform(patch("/api/channels/{channelId}", channelId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"))
        .andExpect(jsonPath("$.details.channelId").value(channelId.toString()));
  }

  @Test
  @DisplayName("채널 삭제 성공 - 204")
  void delete_success() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();

    // when & then
    mockMvc.perform(delete("/api/channels/{channelId}", channelId))
        .andExpect(status().isNoContent());
    then(channelService).should().delete(channelId);
  }

  @Test
  @DisplayName("채널 삭제 실패 - 존재하지 않는 채널이면 404")
  void delete_fail_channelNotFound() throws Exception {
    // given
    UUID channelId = UUID.randomUUID();
    willThrow(new ChannelNotFoundException(channelId)).given(channelService).delete(channelId);

    // when & then
    mockMvc.perform(delete("/api/channels/{channelId}", channelId))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
  }

  @Test
  @DisplayName("사용자의 채널 목록 조회 성공 - 200")
  void findAll_success() throws Exception {
    // given
    UUID userId = UUID.randomUUID();
    given(channelService.findAllByUserId(userId)).willReturn(List.of(
        channelDto(UUID.randomUUID(), ChannelType.PUBLIC, "공지")
    ));

    // when & then
    mockMvc.perform(get("/api/channels").param("userId", userId.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].name").value("공지"));
  }

  private ChannelDto channelDto(UUID id, ChannelType type, String name) {
    return new ChannelDto(id, type, name, null, List.of(), Instant.now());
  }
}
