package com.sprint.mission.discodeit.controller;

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

    private final UUID channelId = UUID.randomUUID();

    @Test
    @DisplayName("공개 채널 생성 성공: 201과 생성된 채널을 반환한다")
    void createPublic_success() throws Exception {
        // given
        PublicChannelCreateRequest request = new PublicChannelCreateRequest("공지", "공지 채널");
        given(channelService.create(request))
                .willReturn(channelDto(ChannelType.PUBLIC, "공지", "공지 채널"));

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
    @DisplayName("공개 채널 생성 실패: 이름이 없으면 400과 필드 오류를 반환한다")
    void createPublic_blankName_fail() throws Exception {
        // given
        PublicChannelCreateRequest request = new PublicChannelCreateRequest(" ", "공지 채널");

        // when & then
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details.name").value("채널 이름은 필수입니다."));
        then(channelService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("비공개 채널 생성 성공: 201을 반환한다")
    void createPrivate_success() throws Exception {
        // given
        PrivateChannelCreateRequest request =
                new PrivateChannelCreateRequest(List.of(UUID.randomUUID(), UUID.randomUUID()));
        given(channelService.create(request)).willReturn(channelDto(ChannelType.PRIVATE, null, null));

        // when & then
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PRIVATE"));
    }

    @Test
    @DisplayName("채널 수정 성공: 200과 수정된 채널을 반환한다")
    void update_success() throws Exception {
        // given
        PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("자유", "자유 채널");
        given(channelService.update(channelId, request))
                .willReturn(channelDto(ChannelType.PUBLIC, "자유", "자유 채널"));

        // when & then
        mockMvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("자유"))
                .andExpect(jsonPath("$.description").value("자유 채널"));
    }

    @Test
    @DisplayName("채널 수정 실패: 이름이 공백이면 400과 필드 오류를 반환한다")
    void update_blankName_fail() throws Exception {
        // given
        PublicChannelUpdateRequest request = new PublicChannelUpdateRequest(" ", "자유 채널");

        // when & then
        mockMvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details.newName").value("채널 이름은 공백일 수 없습니다."));
        then(channelService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("채널 수정 실패: 비공개 채널이면 400을 반환한다")
    void update_privateChannel_fail() throws Exception {
        // given
        PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("자유", "자유 채널");
        given(channelService.update(channelId, request))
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
    @DisplayName("채널 삭제 성공: 204를 반환한다")
    void delete_success() throws Exception {
        mockMvc.perform(delete("/api/channels/{channelId}", channelId))
                .andExpect(status().isNoContent());
        then(channelService).should().delete(channelId);
    }

    @Test
    @DisplayName("채널 삭제 실패: 존재하지 않는 채널이면 404를 반환한다")
    void delete_notFound_fail() throws Exception {
        // given
        willThrow(new ChannelNotFoundException(channelId)).given(channelService).delete(channelId);

        // when & then
        mockMvc.perform(delete("/api/channels/{channelId}", channelId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"))
                .andExpect(jsonPath("$.exceptionType").value("ChannelNotFoundException"));
    }

    @Test
    @DisplayName("채널 목록 조회 성공: 200과 목록을 반환한다")
    void findAll_success() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        given(channelService.findAllByUserId(userId))
                .willReturn(List.of(channelDto(ChannelType.PUBLIC, "공지", "공지 채널")));

        // when & then
        mockMvc.perform(get("/api/channels").param("userId", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("공지"));
    }

    @Test
    @DisplayName("채널 목록 조회 실패: userId 형식이 잘못되면 400을 반환한다")
    void findAll_invalidUserId_fail() throws Exception {
        mockMvc.perform(get("/api/channels").param("userId", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    private ChannelDto channelDto(ChannelType type, String name, String description) {
        return new ChannelDto(channelId, type, name, description, List.of(),
                Instant.parse("2025-01-01T00:00:00Z"));
    }
}