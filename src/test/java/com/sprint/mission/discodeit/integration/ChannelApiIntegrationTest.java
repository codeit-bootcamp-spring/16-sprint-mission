package com.sprint.mission.discodeit.integration;

import com.jayway.jsonpath.JsonPath;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.fixture.ChannelFixture;
import com.sprint.mission.discodeit.fixture.MessageFixture;
import com.sprint.mission.discodeit.fixture.ReadStatusFixture;
import com.sprint.mission.discodeit.fixture.UserFixture;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ChannelApiIntegrationTest {

    private static final String BASE_URL = "/api/channels";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EntityManager em;
    @Autowired
    private ChannelRepository channelRepository;
    @Autowired
    private ReadStatusRepository readStatusRepository;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserStatusRepository userStatusRepository;

    // ===== 생성 =====

    @Test
    @DisplayName("공개 채널을 생성하면 DB에 저장된다")
    void createPublicChannel_success() throws Exception {
        // given
        PublicChannelCreateRequest request = new PublicChannelCreateRequest("공지", "공지 채널");

        // when
        ResultActions result = mockMvc.perform(json(post(BASE_URL + "/public"), request));

        // then
        String response = result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("공지"))
                .andExpect(jsonPath("$.description").value("공지 채널"))
                .andExpect(jsonPath("$.participants").isEmpty())
                .andExpect(jsonPath("$.lastMessageAt").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        flushAndClear();

        UUID channelId = UUID.fromString(JsonPath.read(response, "$.id"));
        Channel saved = channelRepository.findById(channelId).orElseThrow();
        assertThat(saved.getName()).isEqualTo("공지");
        assertThat(saved.getType()).isEqualTo(ChannelType.PUBLIC);
    }

    @Test
    @DisplayName("이름이 공백이면 공개 채널 생성에 실패한다")
    void createPublicChannel_fail_blankName() throws Exception {
        // given
        PublicChannelCreateRequest request = new PublicChannelCreateRequest(" ", "설명");

        // when
        ResultActions result = mockMvc.perform(json(post(BASE_URL + "/public"), request));

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.details.name").exists());
        assertThat(channelRepository.count()).isZero();
    }

    @Test
    @DisplayName("비공개 채널을 생성하면 참여자별 읽음 상태가 저장된다")
    void createPrivateChannel_success() throws Exception {
        // given
        UUID kimId = saveUser("kim", "kim@test.com").getId();
        UUID leeId = saveUser("lee", "lee@test.com").getId();
        flushAndClear();
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of(kimId, leeId));

        // when
        ResultActions result = mockMvc.perform(json(post(BASE_URL + "/private"), request));

        // then
        String response = result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PRIVATE"))
                .andExpect(jsonPath("$.participants[*].username", containsInAnyOrder("kim", "lee")))
                .andReturn().getResponse().getContentAsString();
        flushAndClear();

        UUID channelId = UUID.fromString(JsonPath.read(response, "$.id"));
        assertThat(channelRepository.existsById(channelId)).isTrue();
        assertThat(readStatusRepository.findAllByChannelId(channelId)).hasSize(2);
    }

    @Test
    @DisplayName("존재하지 않는 참여자가 있으면 비공개 채널 생성에 실패한다")
    void createPrivateChannel_fail_userNotFound() throws Exception {
        // given
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of(UUID.randomUUID()));

        // when
        ResultActions result = mockMvc.perform(json(post(BASE_URL + "/private"), request));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        assertThat(channelRepository.count()).isZero();
    }

    // ===== 수정 =====

    @Test
    @DisplayName("공개 채널의 이름과 설명을 수정한다")
    void updateChannel_success() throws Exception {
        // given
        UUID channelId = savePublicChannel().getId();
        flushAndClear();
        PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("새 이름", "새 설명");

        // when
        ResultActions result = mockMvc.perform(json(patch(BASE_URL + "/{channelId}", channelId), request));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새 이름"))
                .andExpect(jsonPath("$.description").value("새 설명"));
        flushAndClear();

        Channel updated = channelRepository.findById(channelId).orElseThrow();
        assertThat(updated.getName()).isEqualTo("새 이름");
        assertThat(updated.getDescription()).isEqualTo("새 설명");
    }

    @Test
    @DisplayName("비공개 채널은 수정할 수 없다")
    void updateChannel_fail_private() throws Exception {
        // given
        UUID channelId = channelRepository.save(ChannelFixture.builder().type(ChannelType.PRIVATE).build()).getId();
        flushAndClear();
        PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("새 이름", "새 설명");

        // when
        ResultActions result = mockMvc.perform(json(patch(BASE_URL + "/{channelId}", channelId), request));

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("존재하지 않는 채널을 수정하면 404를 반환한다")
    void updateChannel_fail_notFound() throws Exception {
        // given
        PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("새 이름", "새 설명");

        // when
        ResultActions result = mockMvc.perform(json(patch(BASE_URL + "/{channelId}", UUID.randomUUID()), request));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }

    // ===== 삭제 =====

    @Test
    @DisplayName("채널을 삭제하면 메시지와 읽음 상태도 삭제된다")
    void deleteChannel_success() throws Exception {
        // given
        User user = saveUser("kim", "kim@test.com");
        Channel channel = savePublicChannel();
        readStatusRepository.save(ReadStatusFixture.builder().user(user).channel(channel).build());
        Message message = messageRepository.save(MessageFixture.builder().author(user).channel(channel).build());
        UUID userId = user.getId();
        UUID channelId = channel.getId();
        UUID messageId = message.getId();
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(delete(BASE_URL + "/{channelId}", channelId));

        // then
        result.andExpect(status().isNoContent());
        flushAndClear();

        assertThat(channelRepository.existsById(channelId)).isFalse();
        assertThat(readStatusRepository.findAllByChannelId(channelId)).isEmpty();
        assertThat(messageRepository.existsById(messageId)).isFalse();
        assertThat(userRepository.existsById(userId)).isTrue();
    }

    @Test
    @DisplayName("존재하지 않는 채널을 삭제하면 404를 반환한다")
    void deleteChannel_fail_notFound() throws Exception {
        // when
        ResultActions result = mockMvc.perform(delete(BASE_URL + "/{channelId}", UUID.randomUUID()));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }

    // ===== 헬퍼 =====

    private User saveUser(String username, String email) {
        User user = userRepository.save(UserFixture.builder().username(username).email(email).build());
        userStatusRepository.save(user.getStatus());
        return user;
    }

    private Channel savePublicChannel() {
        return channelRepository.save(ChannelFixture.builder().name("공지").description("공지 채널").build());
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder builder, Object body)
            throws Exception {
        return builder
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(body));
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }
}
