package com.sprint.mission.discodeit.integration;

import com.jayway.jsonpath.JsonPath;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.fixture.BinaryContentFixture;
import com.sprint.mission.discodeit.fixture.ChannelFixture;
import com.sprint.mission.discodeit.fixture.MessageFixture;
import com.sprint.mission.discodeit.fixture.UserFixture;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import jakarta.persistence.EntityManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MessageApiIntegrationTest {

    private static final String BASE_URL = "/api/messages";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EntityManager em;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserStatusRepository userStatusRepository;
    @Autowired
    private ChannelRepository channelRepository;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private BinaryContentRepository binaryContentRepository;

    @Value("${discodeit.storage.local.root-path}")
    private Path storageRoot;

    private User author;
    private Channel channel;

    @BeforeEach
    void setUp() {
        author = userRepository.save(UserFixture.builder().username("kim").email("kim@test.com").build());
        userStatusRepository.save(author.getStatus());
        channel = channelRepository.save(ChannelFixture.builder().name("공지").description("공지 채널").build());
    }

    // ===== 생성 =====

    @Test
    @DisplayName("첨부파일과 함께 메시지를 생성하면 DB와 저장소에 반영된다")
    void createMessage_success() throws Exception {
        // given
        flushAndClear();
        MessageCreateRequest request =
                new MessageCreateRequest(author.getId(), "안녕하세요", channel.getId());

        // when
        ResultActions result = mockMvc.perform(multipart(BASE_URL)
                .file(requestPart(request))
                .file(attachment("a.txt"))
                .file(attachment("b.txt")));

        // then
        String response = result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("안녕하세요"))
                .andExpect(jsonPath("$.channelId").value(channel.getId().toString()))
                .andExpect(jsonPath("$.author.username").value("kim"))
                .andExpect(jsonPath("$.attachments[*].fileName", containsInAnyOrder("a.txt", "b.txt")))
                .andExpect(jsonPath("$.attachments[*].size", contains(5, 5)))
                .andExpect(jsonPath("$.attachments[*].contentType",
                        contains(MediaType.TEXT_PLAIN_VALUE, MediaType.TEXT_PLAIN_VALUE)))
                .andReturn().getResponse().getContentAsString();
        flushAndClear();

        UUID messageId = UUID.fromString(JsonPath.read(response, "$.id"));
        Message saved = messageRepository.findById(messageId).orElseThrow();
        assertThat(saved.getAttachments()).hasSize(2);

        // 저장소의 실제 내용과 다운로드 API까지 확인
        for (BinaryContent file : saved.getAttachments()) {
            assertThat(Files.readAllBytes(storageRoot.resolve(file.getId().toString())))
                    .isEqualTo("hello".getBytes());

            mockMvc.perform(get("/api/binaryContents/{id}/download", file.getId()))
                    .andExpect(status().isOk())
                    .andExpect(header().exists(HttpHeaders.CONTENT_DISPOSITION))
                    .andExpect(content().bytes("hello".getBytes()));
        }
    }

    @Test
    @DisplayName("존재하지 않는 채널에는 메시지를 생성할 수 없다")
    void createMessage_fail_channelNotFound() throws Exception {
        // given
        MessageCreateRequest request =
                new MessageCreateRequest(author.getId(), "안녕하세요", UUID.randomUUID());

        // when
        ResultActions result = mockMvc.perform(multipart(BASE_URL).file(requestPart(request)));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
        assertThat(messageRepository.count()).isZero();
    }

    // ===== 수정 =====

    @Test
    @DisplayName("메시지 내용을 수정한다")
    void updateMessage_success() throws Exception {
        // given
        UUID messageId = saveMessage(channel, "수정 전").getId();
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(patch(BASE_URL + "/{messageId}", messageId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(new MessageUpdateRequest("수정 후"))));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("수정 후"));
        flushAndClear();

        assertThat(messageRepository.findById(messageId).orElseThrow().getContent())
                .isEqualTo("수정 후");
    }

    @Test
    @DisplayName("1000자를 넘는 내용으로는 수정할 수 없다")
    void updateMessage_fail_tooLong() throws Exception {
        // given
        UUID messageId = saveMessage(channel, "수정 전").getId();
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(patch(BASE_URL + "/{messageId}", messageId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(new MessageUpdateRequest("a".repeat(1001)))));

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.details.newContent").exists());
        assertThat(messageRepository.findById(messageId).orElseThrow().getContent())
                .isEqualTo("수정 전");
    }

    @Test
    @DisplayName("존재하지 않는 메시지를 수정하면 404를 반환한다")
    void updateMessage_fail_notFound() throws Exception {
        // when
        ResultActions result = mockMvc.perform(patch(BASE_URL + "/{messageId}", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(new MessageUpdateRequest("수정 후"))));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    // ===== 삭제 =====

    @Test
    @DisplayName("메시지를 삭제하면 첨부파일 메타데이터도 삭제된다")
    void deleteMessage_success() throws Exception {
        // given
        BinaryContent file = binaryContentRepository.save(
                BinaryContentFixture.builder()
                        .fileName("a.txt").size(5L).contentType(MediaType.TEXT_PLAIN_VALUE).build());
        Message message = MessageFixture.builder()
                .author(author).channel(channel).attachments(List.of(file)).build();
        UUID messageId = messageRepository.save(message).getId();
        UUID fileId = file.getId();
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(delete(BASE_URL + "/{messageId}", messageId));

        // then
        result.andExpect(status().isNoContent());
        flushAndClear();

        assertThat(messageRepository.existsById(messageId)).isFalse();
        assertThat(binaryContentRepository.existsById(fileId)).isFalse();
        assertThat(channelRepository.existsById(channel.getId())).isTrue();
        assertThat(userRepository.existsById(author.getId())).isTrue();
    }

    @Test
    @DisplayName("존재하지 않는 메시지를 삭제하면 404를 반환한다")
    void deleteMessage_fail_notFound() throws Exception {
        // when
        ResultActions result = mockMvc.perform(delete(BASE_URL + "/{messageId}", UUID.randomUUID()));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    // ===== 목록 조회 =====

    @Test
    @DisplayName("해당 채널의 메시지만 최신순으로 조회한다")
    void findMessages_success() throws Exception {
        // given
        Channel other = channelRepository.save(ChannelFixture.builder().name("기타").description("기타 채널").build());
        saveMessage(channel, "첫 번째");
        Thread.sleep(10); // createdAt 순서를 확실히 구분
        saveMessage(channel, "두 번째");
        saveMessage(other, "다른 채널");
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL).param("channelId", channel.getId().toString()));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].content", contains("두 번째", "첫 번째")))
                .andExpect(jsonPath("$.content[0].author.username").value("kim"))
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.nextCursor").doesNotExist());
    }

    @Test
    @DisplayName("커서를 사용해 다음 페이지를 조회한다")
    void findMessages_success_cursorPaging() throws Exception {
        // given
        saveMessage(channel, "첫 번째");
        Thread.sleep(10);
        saveMessage(channel, "두 번째");
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL)
                .param("channelId", channel.getId().toString())
                .param("size", "1"));

        // then
        String firstPage = result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].content", contains("두 번째")))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andReturn().getResponse().getContentAsString();
        String nextCursor = JsonPath.read(firstPage, "$.nextCursor");

        // when
        ResultActions secondResult = mockMvc.perform(get(BASE_URL)
                .param("channelId", channel.getId().toString())
                .param("cursor", nextCursor)
                .param("size", "1"));

        // then
        secondResult.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].content", contains("첫 번째")))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    // ===== 헬퍼 =====

    private Message saveMessage(Channel target, String content) {
        return messageRepository.save(MessageFixture.builder().author(author).channel(target).content(content).build());
    }

    private MockMultipartFile requestPart(MessageCreateRequest request) throws Exception {
        return new MockMultipartFile("messageCreateRequest", "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request));
    }

    private MockMultipartFile attachment(String fileName) {
        return new MockMultipartFile(
                "attachments", fileName, MediaType.TEXT_PLAIN_VALUE, "hello".getBytes());
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }
}
