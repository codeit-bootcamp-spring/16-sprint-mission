package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.service.ChannelService;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.service.UserService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * 통합 테스트 공통 설정. 각 테스트는 트랜잭션 안에서 실행되고 종료 시 롤백된다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
abstract class IntegrationTestSupport {

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected UserService userService;
    @Autowired
    protected ChannelService channelService;
    @Autowired
    protected MessageService messageService;

    protected UserDto createUser(String username) {
        return userService.create(
                new UserCreateRequest(username, username + "@test.com", "password"), Optional.empty());
    }

    protected ChannelDto createPublicChannel(String name) {
        return channelService.create(new PublicChannelCreateRequest(name, name + " 채널"));
    }

    protected MessageDto createMessage(String content, UUID channelId, UUID authorId) {
        return messageService.create(
                new MessageCreateRequest(content, channelId, authorId), List.of());
    }

    protected String toJson(Object value) {
        return objectMapper.writeValueAsString(value);
    }

    protected MockMultipartFile jsonPart(String name, Object value) {
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(value));
    }
}