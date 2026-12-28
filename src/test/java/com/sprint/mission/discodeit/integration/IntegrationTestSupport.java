package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;

import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

// 통합 테스트가 공통으로 쓰는 설정과 도우미 메서드
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
abstract class IntegrationTestSupport {

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected EntityManager em;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    protected ChannelRepository channelRepository;
    @Autowired
    protected MessageRepository messageRepository;

    protected User saveUser(String username, String email) {
        User user = new User(username, email, "password123", null);
        new UserStatus(user, Instant.now());
        return userRepository.save(user);
    }

    protected Channel savePublicChannel(String name) {
        return channelRepository.save(new Channel(ChannelType.PUBLIC, name, "description"));
    }

    protected Channel savePrivateChannel() {
        return channelRepository.save(new Channel(ChannelType.PRIVATE, null, null));
    }

    protected Message saveMessage(String content, Channel channel, User author) {
        return messageRepository.save(new Message(content, channel, author, List.of()));
    }

    // 변경 내용을 DB에 보내고, 이후 조회가 DB에서 새로 읽도록 비운다
    protected void flushAndClear() {
        em.flush();
        em.clear();
    }

    protected MockMultipartFile jsonPart(String name, String json) {
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
                json.getBytes(StandardCharsets.UTF_8));
    }
}