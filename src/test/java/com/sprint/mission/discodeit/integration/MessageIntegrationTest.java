package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.service.ChannelService;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.service.UserService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MessageIntegrationTest {

  @Autowired
  private MockMvc mockMvc;
  @Autowired
  private ObjectMapper objectMapper;
  @Autowired
  private MessageService messageService;
  @Autowired
  private ChannelService channelService;
  @Autowired
  private UserService userService;
  @Autowired
  private MessageRepository messageRepository;

  private UserDto author;
  private ChannelDto channel;

  @BeforeEach
  void setUp() {
    author = userService.create(
        new UserCreateRequest("jiseop", "jiseop@test.com", "password"), Optional.empty());
    channel = channelService.create(new PublicChannelCreateRequest("공지", null));
  }

  @Test
  @DisplayName("메시지 생성 성공 - 첨부파일만 보내도 저장된다")
  void create_success_onlyAttachment() throws Exception {
    // given
    MessageCreateRequest request = new MessageCreateRequest("", channel.id(), author.id());
    MockMultipartFile attachment =
        new MockMultipartFile("attachments", "a.txt", "text/plain", "file".getBytes());

    // when & then
    mockMvc.perform(multipart("/api/messages")
            .file(jsonPart("messageCreateRequest", request))
            .file(attachment))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.author.username").value("jiseop"))
        .andExpect(jsonPath("$.attachments.length()").value(1))
        .andExpect(jsonPath("$.attachments[0].fileName").value("a.txt"));
    assertThat(messageRepository.count()).isEqualTo(1);
  }

  @Test
  @DisplayName("메시지 생성 실패 - 존재하지 않는 채널이면 404")
  void create_fail_channelNotFound() throws Exception {
    // given
    MessageCreateRequest request =
        new MessageCreateRequest("안녕하세요", UUID.randomUUID(), author.id());

    // when & then
    mockMvc.perform(multipart("/api/messages")
            .file(jsonPart("messageCreateRequest", request)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
  }

  @Test
  @DisplayName("메시지 수정 성공")
  void update_success() throws Exception {
    // given
    MessageDto message = createMessage("이전 내용");

    // when & then
    mockMvc.perform(patch("/api/messages/{messageId}", message.id())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(new MessageUpdateRequest("새 내용"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").value("새 내용"));
  }

  @Test
  @DisplayName("메시지 수정 실패 - 존재하지 않는 메시지면 404")
  void update_fail_messageNotFound() throws Exception {
    mockMvc.perform(patch("/api/messages/{messageId}", UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(new MessageUpdateRequest("새 내용"))))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
  }

  @Test
  @DisplayName("메시지 삭제 성공 - DB에서도 삭제된다")
  void delete_success() throws Exception {
    // given
    MessageDto message = createMessage("안녕하세요");

    // when & then
    mockMvc.perform(delete("/api/messages/{messageId}", message.id()))
        .andExpect(status().isNoContent());
    assertThat(messageRepository.count()).isZero();
  }

  @Test
  @DisplayName("메시지 삭제 실패 - 존재하지 않는 메시지면 404")
  void delete_fail_messageNotFound() throws Exception {
    mockMvc.perform(delete("/api/messages/{messageId}", UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
  }

  @Test
  @DisplayName("메시지 목록 조회 성공 - 요청한 개수만큼만 가져오고 다음 페이지 여부를 알려준다")
  void findAllByChannelId_success() throws Exception {
    // given
    createMessage("첫 번째");
    createMessage("두 번째");
    createMessage("세 번째");

    // when & then
    mockMvc.perform(get("/api/messages")
            .param("channelId", channel.id().toString())
            .param("size", "2")
            .param("sort", "createdAt,desc"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(2))
        .andExpect(jsonPath("$.hasNext").value(true))
        .andExpect(jsonPath("$.nextCursor").exists());
  }

  @Test
  @DisplayName("메시지 목록 조회 - 메시지가 없으면 빈 목록을 반환한다")
  void findAllByChannelId_empty() throws Exception {
    mockMvc.perform(get("/api/messages").param("channelId", channel.id().toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(0))
        .andExpect(jsonPath("$.hasNext").value(false));
  }

  private MessageDto createMessage(String content) {
    return messageService.create(
        new MessageCreateRequest(content, channel.id(), author.id()), List.of());
  }

  private MockMultipartFile jsonPart(String name, Object value) {
    return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
        objectMapper.writeValueAsBytes(value));
  }
}
