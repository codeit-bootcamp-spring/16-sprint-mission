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
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class ChannelIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private ChannelRepository channelRepository;
    @Autowired
    private MessageRepository messageRepository;

    @Test
    @DisplayName("공개 채널 생성 성공: 채널이 저장된다")
    void createPublic_success() throws Exception {
        PublicChannelCreateRequest request = new PublicChannelCreateRequest("공지", "공지 채널");

        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("공지"));

        assertThat(channelRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("공개 채널 생성 실패: 이름이 없으면 400을 반환하고 저장하지 않는다")
    void createPublic_blankName_fail() throws Exception {
        PublicChannelCreateRequest request = new PublicChannelCreateRequest("", "공지 채널");

        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details.name").isNotEmpty());

        assertThat(channelRepository.count()).isZero();
    }

    @Test
    @DisplayName("비공개 채널 생성 성공: 참여자 정보를 함께 반환한다")
    void createPrivate_success() throws Exception {
        UserDto woody = createUser("woody");
        UserDto buzz = createUser("buzz");
        PrivateChannelCreateRequest request =
                new PrivateChannelCreateRequest(List.of(woody.id(), buzz.id()));

        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PRIVATE"))
                .andExpect(jsonPath("$.participants.length()").value(2));
    }

    @Test
    @DisplayName("채널 수정 성공: 이름과 설명이 변경된다")
    void update_success() throws Exception {
        ChannelDto channel = createPublicChannel("공지");

        mockMvc.perform(patch("/api/channels/{channelId}", channel.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(new PublicChannelUpdateRequest("자유", "자유 채널"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("자유"))
                .andExpect(jsonPath("$.description").value("자유 채널"));
    }

    @Test
    @DisplayName("채널 수정 실패: 비공개 채널이면 400을 반환한다")
    void update_privateChannel_fail() throws Exception {
        UserDto user = createUser("woody");
        ChannelDto channel =
                channelService.create(new PrivateChannelCreateRequest(List.of(user.id())));

        mockMvc.perform(patch("/api/channels/{channelId}", channel.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(new PublicChannelUpdateRequest("자유", "자유 채널"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"));
    }

    @Test
    @DisplayName("채널 삭제 성공: 채널과 메시지가 함께 삭제된다")
    void delete_success() throws Exception {
        UserDto user = createUser("woody");
        ChannelDto channel = createPublicChannel("공지");
        createMessage("안녕하세요", channel.id(), user.id());

        mockMvc.perform(delete("/api/channels/{channelId}", channel.id()))
                .andExpect(status().isNoContent());

        assertThat(channelRepository.count()).isZero();
        assertThat(messageRepository.count()).isZero();
    }

    @Test
    @DisplayName("채널 삭제 실패: 존재하지 않는 채널이면 404를 반환한다")
    void delete_notFound_fail() throws Exception {
        mockMvc.perform(delete("/api/channels/{channelId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }
}