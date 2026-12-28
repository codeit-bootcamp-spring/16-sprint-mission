package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;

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

import java.util.List;
import java.util.UUID;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ChannelRepository channelRepository;

    @Autowired
    private ReadStatusRepository readStatusRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private BinaryContentRepository binaryContentRepository;

    @Test
    @DisplayName("Public 채널을 생성하면 저장된다")
    void create_public_channel_success() throws Exception {
        // when
        mvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(
                                new ChannelDto.PublicCreateRequest("공지 채널", "공지 채널입니다"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("공지 채널"));
        flushAndClear();

        // then
        List<Channel> channels = channelRepository.findAll();
        assertEquals(1, channels.size());
        assertEquals(ChannelType.PUBLIC, channels.get(0).getType());
        assertEquals("공지 채널", channels.get(0).getName());
        assertEquals("공지 채널입니다", channels.get(0).getDescription());
    }

    @Test
    @DisplayName("이름이 공백뿐인 Public 채널은 생성할 수 없다")
    void create_public_channel_blank_name_fail() throws Exception {
        // when
        mvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(
                                new ChannelDto.PublicCreateRequest(" ", "공지 채널입니다"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        // then
        assertEquals(0, channelRepository.count());
    }

    @Test
    @DisplayName("Private 채널을 생성하면 참여자마다 읽음 상태가 저장된다")
    void create_private_channel_success() throws Exception {
        // given
        User user1 = saveUser("user1");
        User user2 = saveUser("user2");
        flushAndClear();

        // when
        mvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(
                                new ChannelDto.PrivateCreateRequest(List.of(user1.getId(), user2.getId())))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PRIVATE"))
                .andExpect(jsonPath("$.participants.length()").value(2));
        flushAndClear();

        // then
        UUID channelId = channelRepository.findAll().get(0).getId();
        assertTrue(readStatusRepository.existsByUserIdAndChannelId(user1.getId(), channelId));
        assertTrue(readStatusRepository.existsByUserIdAndChannelId(user2.getId(), channelId));
    }

    @Test
    @DisplayName("존재하지 않는 유저가 포함된 Private 채널은 생성할 수 없다")
    void create_private_channel_user_not_found_fail() throws Exception {
        // given
        User user = saveUser("user1");
        flushAndClear();

        // when
        mvc.perform(post("/api/channels/private")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(
                                new ChannelDto.PrivateCreateRequest(List.of(user.getId(), UUID.randomUUID())))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));

        // then
        assertEquals(0, channelRepository.count());
    }

    @Test
    @DisplayName("Public 채널을 수정하면 보낸 값만 바뀐다")
    void update_channel_success() throws Exception {
        // given
        Channel channel = saveChannel(ChannelType.PUBLIC);
        flushAndClear();

        // when
        mvc.perform(patch("/api/channels/{channelId}", channel.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new ChannelDto.UpdateRequest("새 이름", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새 이름"))
                .andExpect(jsonPath("$.description").value("기존 설명"));
        flushAndClear();

        // then
        Channel updated = channelRepository.findById(channel.getId()).orElseThrow();
        assertEquals("새 이름", updated.getName());
        assertEquals("기존 설명", updated.getDescription());
    }

    @Test
    @DisplayName("Private 채널은 수정할 수 없다")
    void update_private_channel_fail() throws Exception {
        // given
        Channel channel = saveChannel(ChannelType.PRIVATE);
        flushAndClear();

        // when
        mvc.perform(patch("/api/channels/{channelId}", channel.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new ChannelDto.UpdateRequest("새 이름", "새 설명"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"));
        flushAndClear();

        // then
        assertEquals("기존 이름", channelRepository.findById(channel.getId()).orElseThrow().getName());
    }

    @Test
    @DisplayName("채널을 삭제하면 메시지, 첨부파일, 읽음 상태도 함께 삭제된다")
    void delete_channel_success() throws Exception {
        // given
        User user = saveUser("user1");
        Channel channel = saveChannel(ChannelType.PRIVATE);
        ReadStatus readStatus = new ReadStatus();
        readStatus.setUser(user);
        readStatus.setChannel(channel);
        entityManager.persist(readStatus);
        Message message = new Message();
        message.setContent("안녕하세요");
        message.setChannel(channel);
        message.setAuthor(user);
        message.getAttachments().add(new BinaryContent("a.png", 1L, MediaType.IMAGE_PNG_VALUE));
        entityManager.persist(message);
        flushAndClear();

        // when
        mvc.perform(delete("/api/channels/{channelId}", channel.getId()))
                .andExpect(status().isNoContent());
        flushAndClear();

        // then
        assertFalse(channelRepository.existsById(channel.getId()));
        assertFalse(messageRepository.existsById(message.getId()));
        assertFalse(binaryContentRepository.existsById(message.getAttachments().get(0).getId()));
        assertFalse(readStatusRepository.existsById(readStatus.getId()));
    }

    @Test
    @DisplayName("존재하지 않는 채널은 삭제할 수 없다")
    void delete_channel_not_found_fail() throws Exception {
        mvc.perform(delete("/api/channels/{channelId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }

    private User saveUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPassword("password1!");
        entityManager.persist(user);
        return user;
    }

    private Channel saveChannel(ChannelType type) {
        Channel channel = new Channel();
        channel.setType(type);
        channel.setName("기존 이름");
        channel.setDescription("기존 설명");
        return channelRepository.save(channel);
    }

    // 준비한 데이터나 요청 결과를 DB에 반영하고, 메모리에 남은 객체가 아닌 DB의 값을 읽도록 비운다
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
