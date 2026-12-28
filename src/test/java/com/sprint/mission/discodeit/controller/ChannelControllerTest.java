package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.ChannelService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChannelController.class)
@ActiveProfiles("test")
public class ChannelControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @MockitoBean
    private ChannelService channelService;

    private final UUID channelId = UUID.randomUUID();

    @Test
    @DisplayName("Public 채널 생성 성공")
    void create_public_success_test() throws Exception {
        // given
        ChannelDto.PublicCreateRequest request = new ChannelDto.PublicCreateRequest("공지 채널", "공지 채널입니다");
        given(channelService.createPublicChannel(any(ChannelDto.PublicCreateRequest.class)))
                .willReturn(createPublicResponse("공지 채널", "공지 채널입니다"));

        // when, then
        mvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(channelId.toString()))
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("공지 채널"))
                .andExpect(jsonPath("$.description").value("공지 채널입니다"));

        ArgumentCaptor<ChannelDto.PublicCreateRequest> captor =
                ArgumentCaptor.forClass(ChannelDto.PublicCreateRequest.class);
        verify(channelService).createPublicChannel(captor.capture());
        assertEquals("공지 채널", captor.getValue().getName());
        assertEquals("공지 채널입니다", captor.getValue().getDescription());
    }

    @Test
    @DisplayName("채널 이름이 공백뿐일 경우 Public 채널 생성 실패")
    void create_public_blank_name_fail_test() throws Exception {
        // given
        ChannelDto.PublicCreateRequest request = new ChannelDto.PublicCreateRequest(" ", "공지 채널입니다");

        // when, then
        mvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.name").exists());
        verifyNoInteractions(channelService);
    }

    @Test
    @DisplayName("Private 채널 생성 성공")
    void create_private_success_test() throws Exception {
        // given
        UserDto.Response user1 =
                new UserDto.Response(UUID.randomUUID(), "user1", "user1@example.com", null, true);
        UserDto.Response user2 =
                new UserDto.Response(UUID.randomUUID(), "user2", "user2@example.com", null, false);
        List<UUID> participantIds = List.of(user1.getId(), user2.getId());
        given(channelService.createPrivateChannel(participantIds)).willReturn(new ChannelDto.Response(
                channelId, ChannelType.PRIVATE, null, null, List.of(user1, user2), null));

        // when, then
        mvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new ChannelDto.PrivateCreateRequest(participantIds))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(channelId.toString()))
                .andExpect(jsonPath("$.type").value("PRIVATE"))
                .andExpect(jsonPath("$.participants.length()").value(2))
                .andExpect(jsonPath("$.participants[0].username").value("user1"))
                .andExpect(jsonPath("$.participants[1].username").value("user2"));
    }

    @Test
    @DisplayName("참여자가 없을 경우 Private 채널 생성 실패")
    void create_private_empty_participants_fail_test() throws Exception {
        // when, then
        mvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new ChannelDto.PrivateCreateRequest(List.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.participantIds").exists());
        verifyNoInteractions(channelService);
    }

    @Test
    @DisplayName("해당 유저가 볼 수 있는 채널 목록 조회 성공")
    void get_channels_success_test() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Instant lastMessageAt = Instant.parse("2026-01-01T00:00:00Z");
        ChannelDto.Response publicChannel = new ChannelDto.Response(
                channelId, ChannelType.PUBLIC, "공지", "공지 채널입니다", List.of(), lastMessageAt);
        ChannelDto.Response privateChannel = new ChannelDto.Response(
                UUID.randomUUID(), ChannelType.PRIVATE, null, null, List.of(), null);
        given(channelService.findAllByUserId(userId)).willReturn(List.of(publicChannel, privateChannel));

        // when, then
        mvc.perform(get("/api/channels").param("userId", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(channelId.toString()))
                .andExpect(jsonPath("$[0].type").value("PUBLIC"))
                .andExpect(jsonPath("$[0].lastMessageAt").value("2026-01-01T00:00:00Z"))
                .andExpect(jsonPath("$[1].id").value(privateChannel.getId().toString()))
                .andExpect(jsonPath("$[1].type").value("PRIVATE"));
    }

    @Test
    @DisplayName("해당 id의 유저가 존재하지 않을 경우 채널 목록 조회 실패")
    void get_channels_user_not_found_fail_test() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        given(channelService.findAllByUserId(userId))
                .willThrow(new UserNotFoundException(Map.of("userId", userId)));

        // when, then
        mvc.perform(get("/api/channels").param("userId", userId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("Public 채널 수정 성공")
    void update_channel_success_test() throws Exception {
        // given
        ChannelDto.UpdateRequest request = new ChannelDto.UpdateRequest("새 이름", "새 설명");
        given(channelService.update(eq(channelId), any(ChannelDto.UpdateRequest.class)))
                .willReturn(createPublicResponse("새 이름", "새 설명"));

        // when, then
        mvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(channelId.toString()))
                .andExpect(jsonPath("$.name").value("새 이름"))
                .andExpect(jsonPath("$.description").value("새 설명"));

        ArgumentCaptor<ChannelDto.UpdateRequest> captor = ArgumentCaptor.forClass(ChannelDto.UpdateRequest.class);
        verify(channelService).update(eq(channelId), captor.capture());
        assertEquals("새 이름", captor.getValue().getNewName());
        assertEquals("새 설명", captor.getValue().getNewDescription());
    }

    @Test
    @DisplayName("설명만 보낼 경우 채널 수정 성공")
    void update_channel_description_only_success_test() throws Exception {
        // given
        given(channelService.update(eq(channelId), any(ChannelDto.UpdateRequest.class)))
                .willReturn(createPublicResponse("기존 이름", "새 설명"));

        // when, then
        mvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newDescription\": \"새 설명\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("기존 이름"))
                .andExpect(jsonPath("$.description").value("새 설명"));
    }

    @Test
    @DisplayName("새 이름이 공백뿐일 경우 채널 수정 실패")
    void update_channel_blank_name_fail_test() throws Exception {
        // given
        ChannelDto.UpdateRequest request = new ChannelDto.UpdateRequest(" ", "새 설명");

        // when, then
        mvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.newName").exists());
        verifyNoInteractions(channelService);
    }

    @Test
    @DisplayName("해당 id의 채널이 존재하지 않을 경우 수정 실패")
    void update_channel_not_found_fail_test() throws Exception {
        // given
        ChannelDto.UpdateRequest request = new ChannelDto.UpdateRequest("새 이름", "새 설명");
        given(channelService.update(eq(channelId), any(ChannelDto.UpdateRequest.class)))
                .willThrow(new ChannelNotFoundException(Map.of("channelId", channelId)));

        // when, then
        mvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }

    @Test
    @DisplayName("Private 채널일 경우 수정 실패")
    void update_private_channel_fail_test() throws Exception {
        // given
        ChannelDto.UpdateRequest request = new ChannelDto.UpdateRequest("새 이름", "새 설명");
        given(channelService.update(eq(channelId), any(ChannelDto.UpdateRequest.class)))
                .willThrow(new PrivateChannelUpdateException(Map.of("channelId", channelId)));

        // when, then
        mvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"));
    }

    @Test
    @DisplayName("채널 삭제 성공")
    void delete_channel_success_test() throws Exception {
        // when, then
        mvc.perform(delete("/api/channels/{channelId}", channelId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(channelService).delete(channelId);
    }

    @Test
    @DisplayName("해당 id의 채널이 존재하지 않을 경우 삭제 실패")
    void delete_channel_not_found_fail_test() throws Exception {
        // given
        willThrow(new ChannelNotFoundException(Map.of("channelId", channelId)))
                .given(channelService).delete(channelId);

        // when, then
        mvc.perform(delete("/api/channels/{channelId}", channelId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }

    private ChannelDto.Response createPublicResponse(String name, String description) {
        return new ChannelDto.Response(channelId, ChannelType.PUBLIC, name, description, List.of(), null);
    }
}
