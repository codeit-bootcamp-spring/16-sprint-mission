package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.type.ChannelType;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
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

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReadStatusRepository readStatusRepository;

    @Autowired
    private EntityManager entityManager;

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

    /** 중복된 참여자 ID가 응답과 DB의 참여 관계에 각각 한 번만 반영되는지 확인합니다. */
    @Test
    @DisplayName("비공개 채널을 생성하면 201을 반환하고 참여자마다 읽음 상태를 하나씩 저장한다")
    void createPrivateChannel_persistsDistinctParticipants() throws Exception {
        // Given - 두 사용자를 등록하고 첫 번째 사용자의 ID를 한 번 더 전달한다.
        User first = userRepository.save(new User("mina", "mina@example.org", "hash", null));
        User second = userRepository.save(new User("june", "june@example.org", "hash", null));
        String request = """
                {"participantIds":["%s","%s","%s"]}
                """.formatted(first.getId(), second.getId(), first.getId());

        // When - 실제 컨트롤러와 서비스를 통해 비공개 채널을 생성한다.
        ResultActions response = mockMvc.perform(post("/api/channels/private")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request));

        // Then - 참여자 순서와 관계없이 요청한 두 사용자만 응답에 포함되어야 한다.
        response.andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PRIVATE"))
                .andExpect(jsonPath("$.participants[*].id", containsInAnyOrder(
                        first.getId().toString(), second.getId().toString())));

        // 1차 캐시를 비운 뒤 H2에서 다시 읽어 응답과 저장된 참여 관계를 대조한다.
        entityManager.flush();
        entityManager.clear();
        List<Channel> channels = channelRepository.findAll();
        assertThat(channels).hasSize(1);
        Channel saved = channels.get(0);
        assertThat(saved.getType()).isEqualTo(ChannelType.PRIVATE);
        response.andExpect(jsonPath("$.id").value(saved.getId().toString()));

        List<ReadStatus> statuses = readStatusRepository.findAllByChannel_Id(saved.getId());
        assertThat(statuses).extracting(status -> status.getUser().getId())
                .containsExactlyInAnyOrder(first.getId(), second.getId());
        assertThat(statuses).extracting(ReadStatus::getLastReadAt).doesNotContainNull();
    }

    /** 참여자 목록이 비어 있으면 요청 검증 단계에서 거절되는지 확인합니다. */
    @Test
    @DisplayName("참여자 목록이 비어 있으면 400을 반환하고 비공개 채널을 저장하지 않는다")
    void createPrivateChannel_rejectsEmptyParticipants() throws Exception {
        // Given - 참여자 ID가 하나도 없는 요청을 준비한다.
        String request = """
                {"participantIds":[]}
                """;

        // When & Then - 검증 오류에 해당 필드가 표시되고 채널과 읽음 상태는 생성되지 않는다.
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.participantIds").exists());

        assertThat(channelRepository.count()).isZero();
        assertThat(readStatusRepository.count()).isZero();
    }

    /** 일부 참여자만 존재할 때 유효한 사용자만으로 채널이 생성되지 않는지 확인합니다. */
    @Test
    @DisplayName("존재하지 않는 참여자가 섞여 있으면 404를 반환하고 아무것도 저장하지 않는다")
    void createPrivateChannel_rejectsUnknownParticipant() throws Exception {
        // Given - 첫 번째 사용자는 존재하지만 두 번째 사용자는 등록되지 않았다.
        User member = userRepository.saveAndFlush(new User("mina", "mina@example.org", "hash", null));
        UUID missingId = UUID.randomUUID();
        String request = """
                {"participantIds":["%s","%s"]}
                """.formatted(member.getId(), missingId);

        // When & Then - 조회에 실패한 ID가 응답에 담기고 참여 관계도 남지 않아야 한다.
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.details.userId").value(missingId.toString()));

        assertThat(channelRepository.count()).isZero();
        assertThat(readStatusRepository.count()).isZero();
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
