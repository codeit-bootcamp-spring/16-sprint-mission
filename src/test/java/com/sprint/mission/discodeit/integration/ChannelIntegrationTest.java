package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.service.ChannelService;
import com.sprint.mission.discodeit.service.UserService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ChannelIntegrationTest {

  @Autowired
  private MockMvc mockMvc;
  @Autowired
  private ObjectMapper objectMapper;
  @Autowired
  private ChannelService channelService;
  @Autowired
  private UserService userService;
  @Autowired
  private ChannelRepository channelRepository;

  @Test
  @DisplayName("공개 채널 생성 성공 - DB에 저장된다")
  void createPublic_success() throws Exception {
    // given
    PublicChannelCreateRequest request = new PublicChannelCreateRequest("공지", "공지 채널");

    // when & then
    mockMvc.perform(post("/api/channels/public")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.type").value("PUBLIC"))
        .andExpect(jsonPath("$.name").value("공지"));
    assertThat(channelRepository.count()).isEqualTo(1);
  }

  @Test
  @DisplayName("공개 채널 생성 실패 - 이름이 비어 있으면 400이고 저장되지 않는다")
  void createPublic_fail_validation() throws Exception {
    // given
    PublicChannelCreateRequest request = new PublicChannelCreateRequest("", null);

    // when & then
    mockMvc.perform(post("/api/channels/public")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    assertThat(channelRepository.count()).isZero();
  }

  @Test
  @DisplayName("비공개 채널 생성 성공 - 참여자 정보가 함께 반환된다")
  void createPrivate_success() throws Exception {
    // given
    UserDto user1 = createUser("user1");
    UserDto user2 = createUser("user2");
    PrivateChannelCreateRequest request =
        new PrivateChannelCreateRequest(List.of(user1.id(), user2.id()));

    // when & then
    mockMvc.perform(post("/api/channels/private")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.type").value("PRIVATE"))
        .andExpect(jsonPath("$.participants.length()").value(2));
  }

  @Test
  @DisplayName("비공개 채널 생성 실패 - 참여자가 없으면 400이고 저장되지 않는다")
  void createPrivate_fail_validation() throws Exception {
    // given
    PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of());

    // when & then
    mockMvc.perform(post("/api/channels/private")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    assertThat(channelRepository.count()).isZero();
  }

  @Test
  @DisplayName("채널 수정 성공")
  void update_success() throws Exception {
    // given
    ChannelDto channel = channelService.create(new PublicChannelCreateRequest("공지", null));
    PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("새 이름", "새 설명");

    // when & then
    mockMvc.perform(patch("/api/channels/{channelId}", channel.id())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("새 이름"))
        .andExpect(jsonPath("$.description").value("새 설명"));
  }

  @Test
  @DisplayName("채널 수정 실패 - 비공개 채널이면 400")
  void update_fail_privateChannel() throws Exception {
    // given
    UserDto user = createUser("user1");
    ChannelDto channel =
        channelService.create(new PrivateChannelCreateRequest(List.of(user.id())));
    PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("새 이름", "새 설명");

    // when & then
    mockMvc.perform(patch("/api/channels/{channelId}", channel.id())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"));
  }

  @Test
  @DisplayName("채널 삭제 성공 - DB에서도 삭제된다")
  void delete_success() throws Exception {
    // given
    ChannelDto channel = channelService.create(new PublicChannelCreateRequest("공지", null));

    // when & then
    mockMvc.perform(delete("/api/channels/{channelId}", channel.id()))
        .andExpect(status().isNoContent());
    assertThat(channelRepository.count()).isZero();
  }

  @Test
  @DisplayName("채널 삭제 실패 - 존재하지 않는 채널이면 404")
  void delete_fail_channelNotFound() throws Exception {
    mockMvc.perform(delete("/api/channels/{channelId}", UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
  }

  private UserDto createUser(String username) {
    return userService.create(
        new UserCreateRequest(username, username + "@test.com", "password"), Optional.empty());
  }
}
