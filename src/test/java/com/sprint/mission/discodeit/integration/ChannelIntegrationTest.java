package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChannelIntegrationTest extends IntegrationTestSupport {

    @Autowired
    ReadStatusRepository readStatusRepository;

    @Test
    @DisplayName("Public 채널 생성 성공 - DB에 저장된다")
    void createPublicChannelSuccess() throws Exception {
        // when
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "public channel", "description": "description"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("public channel"))
                .andExpect(jsonPath("$.participants.length()").value(0));

        // then
        flushAndClear();
        assertThat(channelRepository.findAll())
                .extracting(Channel::getName)
                .containsExactly("public channel");
    }

    @Test
    @DisplayName("Public 채널 생성 실패 - 이미 존재하는 이름 409")
    void createPublicChannelFailByDuplicateName() throws Exception {
        // given
        savePublicChannel("public channel");
        flushAndClear();

        // when
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "public channel", "description": "description"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_CHANNEL_NAME"));

        // then
        assertThat(channelRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Private 채널 생성 성공 - 참여자별 읽음 상태가 함께 저장된다")
    void createPrivateChannelSuccess() throws Exception {
        // given
        UUID userId1 = saveUser("tester1", "test1@test.com").getId();
        UUID userId2 = saveUser("tester2", "test2@test.com").getId();
        flushAndClear();

        // when
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"participantIds": ["%s", "%s"]}
                                """.formatted(userId1, userId2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PRIVATE"))
                .andExpect(jsonPath("$.participants[*].username",
                        containsInAnyOrder("tester1", "tester2")));

        // then
        flushAndClear();
        assertThat(readStatusRepository.findAllByUserId(userId1)).hasSize(1);
        assertThat(readStatusRepository.findAllByUserId(userId2)).hasSize(1);
    }

    @Test
    @DisplayName("Private 채널 생성 실패 - 존재하지 않는 참여자 404")
    void createPrivateChannelFailByUserNotFound() throws Exception {
        // given
        UUID userId = saveUser("tester", "test@test.com").getId();
        UUID unknownId = UUID.randomUUID();
        flushAndClear();

        // when
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"participantIds": ["%s", "%s"]}
                                """.formatted(userId, unknownId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.details.userId").value(unknownId.toString()));

        // then
        assertThat(channelRepository.count()).isZero();
    }

    @Test
    @DisplayName("채널 수정 성공 - 변경한 값이 DB에 반영된다")
    void updateChannelSuccess() throws Exception {
        // given
        UUID channelId = savePublicChannel("public channel").getId();
        flushAndClear();

        // when
        mockMvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newName": "update channel", "newDescription": "update"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("update channel"));

        // then
        flushAndClear();
        Channel updated = channelRepository.findById(channelId).orElseThrow();
        assertThat(updated.getName()).isEqualTo("update channel");
        assertThat(updated.getDescription()).isEqualTo("update");
    }

    @Test
    @DisplayName("채널 수정 실패 - Private 채널은 수정 불가 400")
    void updateChannelFailByPrivate() throws Exception {
        // given
        UUID channelId = savePrivateChannel().getId();
        flushAndClear();

        // when
        mockMvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newName": "update channel"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"));

        // then
        flushAndClear();
        assertThat(channelRepository.findById(channelId).orElseThrow().getName()).isNull();
    }

    @Test
    @DisplayName("채널 삭제 성공 - 메세지와 읽음 상태도 함께 삭제된다")
    void deleteChannelSuccess() throws Exception {
        // given
        User user = saveUser("tester", "test@test.com");
        Channel channel = savePublicChannel("public channel");
        saveMessage("hello", channel, user);
        readStatusRepository.save(new ReadStatus(user, channel, Instant.now()));
        flushAndClear();

        // when
        mockMvc.perform(delete("/api/channels/{channelId}", channel.getId()))
                .andExpect(status().isNoContent());

        // then
        flushAndClear();
        assertThat(channelRepository.findById(channel.getId())).isEmpty();
        assertThat(messageRepository.count()).isZero();
        assertThat(readStatusRepository.count()).isZero();
    }

    @Test
    @DisplayName("채널 삭제 실패 - 존재하지 않는 채널 404")
    void deleteChannelFailByNotFound() throws Exception {
        // when, then
        mockMvc.perform(delete("/api/channels/{channelId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }
}