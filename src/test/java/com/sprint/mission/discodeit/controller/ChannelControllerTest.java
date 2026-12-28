package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.channel.ChannelDto;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.ChannelService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChannelController.class)
@ActiveProfiles("test")
class ChannelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ChannelService channelService;

    @Test
    @DisplayName("공개 채널 생성 성공")
    void createPublicChannelSuccess() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        PublicChannelCreateRequest request = PublicChannelCreateRequest.builder()
                .name("일반 채널")
                .description("자유롭게 대화하는 채널입니다.")
                .build();

        ChannelDto channelDto = ChannelDto.builder()
                .id(channelId)
                .type(ChannelType.PUBLIC)
                .name(request.name())
                .description(request.description())
                .participants(List.of())
                .build();

        when(channelService.createPublicChannel(request))
                .thenReturn(channelDto);

        // when & then
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(channelId.toString()))
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("일반 채널"))
                .andExpect(jsonPath("$.description").value("자유롭게 대화하는 채널입니다."));

        verify(channelService).createPublicChannel(request);
    }

    @Test
    @DisplayName("채널 이름이 없으면 공개 채널 생성 실패")
    void createPublicChannelFail() throws Exception {
        // given
        PublicChannelCreateRequest request = PublicChannelCreateRequest.builder()
                .name("")
                .description("공개 채널입니다.")
                .build();

        // when & then
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(channelService, never()).createPublicChannel(any());
    }

    @Test
    @DisplayName("비공개 채널 생성 성공")
    void createPrivateChannelSuccess() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        PrivateChannelCreateRequest request = PrivateChannelCreateRequest.builder()
                .participantIds(List.of(userId))
                .build();

        ChannelDto channelDto = ChannelDto.builder()
                .id(channelId)
                .type(ChannelType.PRIVATE)
                .name(null)
                .description(null)
                .participants(List.of())
                .build();

        when(channelService.createPrivateChannel(request))
                .thenReturn(channelDto);

        // when & then
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(channelId.toString()))
                .andExpect(jsonPath("$.type").value("PRIVATE"));

        verify(channelService).createPrivateChannel(request);
    }

    @Test
    @DisplayName("참여자가 없으면 비공개 채널 생성 실패")
    void createPrivateChannelFail() throws Exception {
        // given
        PrivateChannelCreateRequest request = PrivateChannelCreateRequest.builder()
                .participantIds(List.of())
                .build();

        // when & then
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(channelService, never()).createPrivateChannel(any());
    }

    @Test
    @DisplayName("접근 가능한 채널 목록 조회 성공")
    void findAccessibleChannelsSuccess() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID publicChannelId = UUID.randomUUID();
        UUID privateChannelId = UUID.randomUUID();

        ChannelDto publicChannelDto = ChannelDto.builder()
                .id(publicChannelId)
                .type(ChannelType.PUBLIC)
                .name("공개 채널")
                .build();

        ChannelDto privateChannelDto = ChannelDto.builder()
                .id(privateChannelId)
                .type(ChannelType.PRIVATE)
                .build();

        when(channelService.findAccessibleChannelsByUserId(userId))
                .thenReturn(List.of(publicChannelDto, privateChannelDto));

        // when & then
        mockMvc.perform(get("/api/channels")
                        .param("userId", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(publicChannelId.toString()))
                .andExpect(jsonPath("$[0].type").value("PUBLIC"))
                .andExpect(jsonPath("$[0].name").value("공개 채널"))
                .andExpect(jsonPath("$[1].id").value(privateChannelId.toString()))
                .andExpect(jsonPath("$[1].type").value("PRIVATE"));

        verify(channelService).findAccessibleChannelsByUserId(userId);
    }

    @Test
    @DisplayName("존재하지 않는 사용자의 채널 목록 조회 실패")
    void findAccessibleChannelsFail() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        when(channelService.findAccessibleChannelsByUserId(userId))
                .thenThrow(new UserNotFoundException(userId));

        // when & then
        mockMvc.perform(get("/api/channels")
                        .param("userId", userId.toString()))
                .andExpect(status().isNotFound());

        verify(channelService).findAccessibleChannelsByUserId(userId);
    }

    @Test
    @DisplayName("공개 채널 수정 성공")
    void updateChannelSuccess() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        PublicChannelUpdateRequest request = PublicChannelUpdateRequest.builder()
                .newName("변경된 채널")
                .newDescription("변경된 채널 설명입니다.")
                .build();

        ChannelDto channelDto = ChannelDto.builder()
                .id(channelId)
                .type(ChannelType.PUBLIC)
                .name(request.newName())
                .description(request.newDescription())
                .build();

        when(channelService.updateChannel(channelId, request))
                .thenReturn(channelDto);

        // when & then
        mockMvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(channelId.toString()))
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("변경된 채널"))
                .andExpect(jsonPath("$.description").value("변경된 채널 설명입니다."));

        verify(channelService).updateChannel(channelId, request);
    }

    @Test
    @DisplayName("존재하지 않는 채널 수정 실패")
    void updateChannelFail() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        PublicChannelUpdateRequest request = PublicChannelUpdateRequest.builder()
                .newName("변경된 채널")
                .build();

        when(channelService.updateChannel(channelId, request))
                .thenThrow(new ChannelNotFoundException(channelId));

        // when & then
        mockMvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        verify(channelService).updateChannel(channelId, request);
    }

    @Test
    @DisplayName("채널 삭제 성공")
    void deleteChannelSuccess() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        // when & then
        mockMvc.perform(delete("/api/channels/{channelId}", channelId))
                .andExpect(status().isNoContent());

        verify(channelService).deleteChannel(channelId);
    }

    @Test
    @DisplayName("존재하지 않는 채널 삭제 실패")
    void deleteChannelFail() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        doThrow(new ChannelNotFoundException(channelId))
                .when(channelService).deleteChannel(channelId);

        // when & then
        mockMvc.perform(delete("/api/channels/{channelId}", channelId))
                .andExpect(status().isNotFound());

        verify(channelService).deleteChannel(channelId);
    }
}
