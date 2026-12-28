package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.ChannelType;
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

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChannelController.class)
@ActiveProfiles("test")
class ChannelControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ChannelService channelService;

    private ChannelDto publicChannelDto(UUID channelId, String name) {
        return new ChannelDto(channelId, ChannelType.PUBLIC, name, "description",
                List.of(), Instant.now());
    }

    @Test
    @DisplayName("Public 채널 생성 성공 테스트 - 201")
    void createPublicChannelSuccess() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();
        when(channelService.create(any(PublicChannelCreateRequest.class)))
                .thenReturn(publicChannelDto(channelId, "public channel"));

        // when, then
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "public channel", "description": "description"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(channelId.toString()))
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("public channel"));
    }

    @Test
    @DisplayName("Public 채널 생성 실패 테스트 - 이름이 비어 있음 400")
    void createPublicChannelFailByValidation() throws Exception {
        // when, then
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "description": "description"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.details.name").exists());

        verifyNoInteractions(channelService);
    }

    @Test
    @DisplayName("Private 채널 생성 성공 테스트 - 201")
    void createPrivateChannelSuccess() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UserDto participant = new UserDto(userId, "tester", "test@test.com", null, true);
        when(channelService.create(any(PrivateChannelCreateRequest.class)))
                .thenReturn(new ChannelDto(channelId, ChannelType.PRIVATE, null, null,
                        List.of(participant), Instant.now()));

        // when, then
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"participantIds": ["%s"]}
                                """.formatted(userId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PRIVATE"))
                .andExpect(jsonPath("$.participants.length()").value(1))
                .andExpect(jsonPath("$.participants[0].id").value(userId.toString()));
    }

    @Test
    @DisplayName("채널 수정 성공 테스트 - 200")
    void updateChannelSuccess() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();
        when(channelService.update(eq(channelId), any(PublicChannelUpdateRequest.class)))
                .thenReturn(publicChannelDto(channelId, "update channel"));

        // when, then
        mockMvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newName": "update channel"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("update channel"));
    }

    @Test
    @DisplayName("채널 수정 실패 테스트 - Private 채널은 수정 불가 400")
    void updateChannelFailByPrivate() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();
        when(channelService.update(eq(channelId), any(PublicChannelUpdateRequest.class)))
                .thenThrow(new PrivateChannelUpdateException(channelId));

        // when, then
        mockMvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newName": "update channel"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"))
                .andExpect(jsonPath("$.details.channelId").value(channelId.toString()));
    }

    @Test
    @DisplayName("사용자별 채널 목록 조회 성공 테스트 - 200")
    void findAllChannelsSuccess() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        when(channelService.findAllByUserId(userId)).thenReturn(List.of(
                publicChannelDto(UUID.randomUUID(), "channel1"),
                publicChannelDto(UUID.randomUUID(), "channel2")));

        // when, then
        mockMvc.perform(get("/api/channels").param("userId", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("channel1"))
                .andExpect(jsonPath("$[1].name").value("channel2"));
    }

    @Test
    @DisplayName("채널 삭제 성공 테스트 - 204")
    void deleteChannelSuccess() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        // when, then
        mockMvc.perform(delete("/api/channels/{channelId}", channelId))
                .andExpect(status().isNoContent());

        verify(channelService).delete(channelId);
    }

    @Test
    @DisplayName("채널 삭제 실패 테스트 - 해당 채널이 없음 404")
    void deleteChannelFailByNotFound() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();
        doThrow(new ChannelNotFoundException(channelId)).when(channelService).delete(channelId);

        // when, then
        mockMvc.perform(delete("/api/channels/{channelId}", channelId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }
}