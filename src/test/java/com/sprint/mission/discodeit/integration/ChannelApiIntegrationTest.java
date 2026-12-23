package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.repository.ChannelRepository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 실제 Spring 컨텍스트와 H2 인메모리 DB를 사용해 채널 API 전체 흐름을 검증합니다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("채널 API 통합 테스트")
class ChannelApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChannelRepository channelRepository;

    @Test
    @DisplayName("공개 채널을 생성하면 DB에 저장되고 201과 채널 JSON을 반환한다")
    void createPublicChannel_persistsAndReturnsCreated() throws Exception {
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"general","description":"일반 채널"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("general"));

        assertThat(channelRepository.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("공개 채널 이름이 공백이면 400을 반환하고 저장하지 않는다")
    void createPublicChannel_rejectsBlankName() throws Exception {
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" ","description":"일반 채널"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        assertThat(channelRepository.count()).isZero();
    }

    @Test
    @DisplayName("공개 채널을 수정하면 DB에 반영되고 200과 수정된 JSON을 반환한다")
    void updateChannel_updatesAndReturnsOk() throws Exception {
        // Given
        Channel saved = channelRepository.saveAndFlush(new Channel("general", "설명"));

        // When & Then
        mockMvc.perform(patch("/api/channels/{channelId}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newName":"notice"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId().toString()))
                .andExpect(jsonPath("$.name").value("notice"));

        assertThat(channelRepository.findById(saved.getId()).orElseThrow().getName())
                .isEqualTo("notice");
    }

    @Test
    @DisplayName("비공개 채널을 수정하면 400을 반환한다")
    void updateChannel_rejectsPrivateChannel() throws Exception {
        // Given
        Channel privateChannel = channelRepository.saveAndFlush(Channel.createPrivateChannel());

        // When & Then
        mockMvc.perform(patch("/api/channels/{channelId}", privateChannel.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newName":"notice"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"));
    }

    @Test
    @DisplayName("채널을 삭제하면 DB에서 제거되고 204를 반환한다")
    void deleteChannel_deletesAndReturnsNoContent() throws Exception {
        // Given
        Channel saved = channelRepository.saveAndFlush(new Channel("general", "설명"));

        // When & Then
        mockMvc.perform(delete("/api/channels/{channelId}", saved.getId()))
                .andExpect(status().isNoContent());

        assertThat(channelRepository.existsById(saved.getId())).isFalse();
    }

    @Test
    @DisplayName("존재하지 않는 채널을 삭제하면 404를 반환한다")
    void deleteChannel_returnsNotFound() throws Exception {
        UUID missingId = UUID.randomUUID();

        mockMvc.perform(delete("/api/channels/{channelId}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }
}
