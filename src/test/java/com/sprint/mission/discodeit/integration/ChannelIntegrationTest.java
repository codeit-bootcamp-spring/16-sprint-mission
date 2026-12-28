package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.User;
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
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
    private ChannelRepository channelRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReadStatusRepository readStatusRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("공개 채널 생성 성공 및 데이터베이스 저장 확인")
    void createPublicChannelSuccess() throws Exception {
        // given
        PublicChannelCreateRequest request = PublicChannelCreateRequest.builder()
                .name("일반 채널")
                .description("자유롭게 대화하는 채널입니다.")
                .build();

        // when
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("일반 채널"))
                .andExpect(jsonPath("$.description").value("자유롭게 대화하는 채널입니다."));

        // then
        entityManager.flush();
        entityManager.clear();

        List<Channel> channels =
                channelRepository.findByType(ChannelType.PUBLIC);

        assertEquals(1, channels.size());

        Channel savedChannel = channels.get(0);

        assertNotNull(savedChannel.getId());
        assertEquals(ChannelType.PUBLIC, savedChannel.getType());
        assertEquals("일반 채널", savedChannel.getName());
        assertEquals("자유롭게 대화하는 채널입니다.", savedChannel.getDescription());
    }

    @Test
    @DisplayName("채널 이름이 없으면 공개 채널 생성 실패")
    void createPublicChannelFail() throws Exception {
        // given
        PublicChannelCreateRequest request = PublicChannelCreateRequest.builder()
                .name("")
                .description("공개 채널입니다.")
                .build();

        // when
        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        // then
        assertTrue(channelRepository.findByType(ChannelType.PUBLIC).isEmpty());
    }

    @Test
    @DisplayName("비공개 채널 생성 성공 및 참여자 정보 저장 확인")
    void createPrivateChannelSuccess() throws Exception {
        // given
        User user = userRepository.saveAndFlush(
                new User("user1234", "1234", "user1234@example.com")
        );

        UUID userId = user.getId();

        PrivateChannelCreateRequest request = PrivateChannelCreateRequest.builder()
                .participantIds(List.of(userId))
                .build();

        // when
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PRIVATE"));

        // then
        entityManager.flush();
        entityManager.clear();

        List<Channel> channels =
                channelRepository.findByType(ChannelType.PRIVATE);

        assertEquals(1, channels.size());

        Channel savedChannel = channels.get(0);

        assertNotNull(savedChannel.getId());
        assertEquals(ChannelType.PRIVATE, savedChannel.getType());
        assertNull(savedChannel.getName());
        assertNull(savedChannel.getDescription());

        assertTrue(readStatusRepository.findByUserIdAndChannelId(
                userId,
                savedChannel.getId()
        ).isPresent());
    }

    @Test
    @DisplayName("존재하지 않는 참여자로 비공개 채널 생성 실패")
    void createPrivateChannelFail() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        PrivateChannelCreateRequest request = PrivateChannelCreateRequest.builder()
                .participantIds(List.of(userId))
                .build();

        // when & then
        mockMvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("공개 채널 수정 성공 및 데이터베이스 반영 확인")
    void updateChannelSuccess() throws Exception {
        // given
        Channel channel = channelRepository.saveAndFlush(
                new Channel(
                        ChannelType.PUBLIC,
                        "일반 채널",
                        "기존 설명입니다."
                )
        );

        UUID channelId = channel.getId();

        PublicChannelUpdateRequest request = PublicChannelUpdateRequest.builder()
                .newName("변경된 채널")
                .newDescription("변경된 설명입니다.")
                .build();

        // when
        mockMvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(channelId.toString()))
                .andExpect(jsonPath("$.name").value("변경된 채널"))
                .andExpect(jsonPath("$.description").value("변경된 설명입니다."));

        // then
        entityManager.flush();
        entityManager.clear();

        Channel updatedChannel = channelRepository.findById(channelId)
                .orElseThrow();

        assertEquals("변경된 채널", updatedChannel.getName());
        assertEquals("변경된 설명입니다.", updatedChannel.getDescription());
    }

    @Test
    @DisplayName("존재하지 않는 채널 수정 실패")
    void updateChannelFail() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        PublicChannelUpdateRequest request = PublicChannelUpdateRequest.builder()
                .newName("변경된 채널")
                .build();

        // when & then
        mockMvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("채널 삭제 성공 및 데이터베이스 삭제 확인")
    void deleteChannelSuccess() throws Exception {
        // given
        Channel channel = channelRepository.saveAndFlush(
                new Channel(
                        ChannelType.PUBLIC,
                        "일반 채널",
                        "공개 채널입니다."
                )
        );

        UUID channelId = channel.getId();

        // when
        mockMvc.perform(delete("/api/channels/{channelId}", channelId))
                .andExpect(status().isNoContent());

        // then
        entityManager.flush();
        entityManager.clear();

        assertFalse(channelRepository.existsById(channelId));
    }

    @Test
    @DisplayName("존재하지 않는 채널 삭제 실패")
    void deleteChannelFail() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        // when & then
        mockMvc.perform(delete("/api/channels/{channelId}", channelId))
                .andExpect(status().isNotFound());
    }
}
