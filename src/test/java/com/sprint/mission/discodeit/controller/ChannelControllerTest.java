package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.request.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.type.ChannelType;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.service.ChannelService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ChannelService를 모의하여 요청 바인딩, 검증, 상태 코드, JSON 응답을 검증합니다.
 */
@WebMvcTest(ChannelController.class)
@ActiveProfiles("test")
@DisplayName("채널 컨트롤러 슬라이스 테스트")
class ChannelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChannelService channelService;

    private final UUID id = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    @Test
    @DisplayName("공개 채널을 생성하면 201과 채널 JSON을 반환한다")
    void createPublicChannel_returnsCreated() throws Exception {
        // Given
        given(channelService.createPublicChannel(
                new PublicChannelCreateRequest("general", "설명")))
                .willReturn(publicChannel("general"));

        // When & Then
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"general","description":"설명"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("general"));
    }

    @Test
    @DisplayName("공개 채널 이름이 공백이면 400을 반환한다")
    void createPublicChannel_rejectsBlankName() throws Exception {
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" ","description":"설명"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.name").value("채널 이름은 필수입니다."));

        then(channelService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("비공개 채널을 생성하면 201을 반환한다")
    void createPrivateChannel_returnsCreated() throws Exception {
        // Given
        given(channelService.createPrivateChannel(
                new PrivateChannelCreateRequest(List.of(userId))))
                .willReturn(new ChannelDto(
                        id, ChannelType.PRIVATE, null, null, List.of(), null));

        // When & Then
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"participantIds\":[\"%s\"]}".formatted(userId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PRIVATE"));
    }

    @Test
    @DisplayName("참여자가 없으면 비공개 채널 생성에 실패한다")
    void createPrivateChannel_rejectsEmptyParticipants() throws Exception {
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"participantIds":[]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.participantIds")
                        .value("참여자 ID가 필요합니다."));

        then(channelService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("사용자의 채널 목록을 JSON 배열로 반환한다")
    void findByUserId_returnsChannels() throws Exception {
        // Given
        given(channelService.findAllByUserId(userId))
                .willReturn(List.of(publicChannel("general")));

        // When & Then
        mockMvc.perform(get("/api/channels").param("userId", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("general"));
    }

    @Test
    @DisplayName("userId가 없으면 채널 조회에 실패한다")
    void findByUserId_rejectsMissingUserId() throws Exception {
        mockMvc.perform(get("/api/channels"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        then(channelService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("채널을 수정하면 200과 수정된 JSON을 반환한다")
    void updateChannel_returnsUpdated() throws Exception {
        // Given
        given(channelService.updateChannel(
                id, new PublicChannelUpdateRequest("notice", null)))
                .willReturn(publicChannel("notice"));

        // When & Then
        mockMvc.perform(patch("/api/channels/{channelId}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newName":"notice"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("notice"));
    }

    @Test
    @DisplayName("비공개 채널은 수정할 수 없다")
    void updateChannel_rejectsPrivateChannel() throws Exception {
        // Given
        given(channelService.updateChannel(eq(id), any(PublicChannelUpdateRequest.class)))
                .willThrow(new PrivateChannelUpdateException(id));

        // When & Then
        mockMvc.perform(patch("/api/channels/{channelId}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newName":"notice"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"));
    }

    @Test
    @DisplayName("없는 채널을 수정하면 404를 반환한다")
    void updateChannel_returnsNotFound() throws Exception {
        // Given
        given(channelService.updateChannel(eq(id), any(PublicChannelUpdateRequest.class)))
                .willThrow(new ChannelNotFoundException(id));

        // When & Then
        mockMvc.perform(patch("/api/channels/{channelId}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newName":"notice"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"))
                .andExpect(jsonPath("$.details.channelId").value(id.toString()));
    }

    @Test
    @DisplayName("채널을 삭제하면 204를 반환한다")
    void deleteChannel_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/channels/{channelId}", id))
                .andExpect(status().isNoContent());

        then(channelService).should().deleteChannel(id);
    }

    @Test
    @DisplayName("없는 채널을 삭제하면 404를 반환한다")
    void deleteChannel_returnsNotFound() throws Exception {
        // Given
        willThrow(new ChannelNotFoundException(id)).given(channelService).deleteChannel(id);

        // When & Then
        mockMvc.perform(delete("/api/channels/{channelId}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }

    private ChannelDto publicChannel(String name) {
        return new ChannelDto(id, ChannelType.PUBLIC, name, "설명", List.of(), null);
    }
}