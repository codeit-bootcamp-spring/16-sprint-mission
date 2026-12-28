package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageFindAllRequest;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.service.MessageService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MessageController.class)
public class MessageControllerTest {
    private static final String BASE_URL = "/api/messages";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MessageService messageService;

    @Test
    @DisplayName("채널 ID로 메시지를 생성일 내림차순으로 조회한다")
    void findMessagesByChannelIdWithCursor_Success() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();

        Instant createdAt = Instant.parse("2026-12-26T00:00:00Z");

        UserDto author = new UserDto(
                authorId,
                "김코드",
                "kimcode123@codeit.com",
                null,
                true
        );

        MessageDto messageDto = new MessageDto(
                messageId,
                createdAt,
                createdAt,
                "안녕하세요!",
                channelId,
                author,
                List.of()
        );

        PageResponse<MessageDto> response = new PageResponse<>(
                List.of(messageDto),
                null,
                50,
                false,
                1L
        );

        given(messageService.findMessagesByChannelIdWithCursor(
                any(MessageFindAllRequest.class),
                any(Pageable.class)
        )).willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL).param("channelId", channelId.toString()));

        // then
        result.andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(messageId.toString()))
                .andExpect(jsonPath("$.content[0].content").value("안녕하세요!"))
                .andExpect(jsonPath("$.content[0].channelId").value(channelId.toString()))
                .andExpect(jsonPath("$.content[0].author.id").value(authorId.toString()))
                .andExpect(jsonPath("$.content[0].author.username").value("김코드"))
                .andExpect(jsonPath("$.content[0].author.email").value("kimcode123@codeit.com"))
                .andExpect(jsonPath("$.content[0].author.online").value(true))
                .andExpect(jsonPath("$.content[0].attachments").isArray())
                .andExpect(jsonPath("$.content[0].attachments", hasSize(0)))
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.totalElements").value(1));

        then(messageService).should().findMessagesByChannelIdWithCursor(
                argThat(actual -> actual.channelId().equals(channelId)),
                argThat(pageable ->
                        pageable.getPageNumber() == 0
                                && pageable.getPageSize() == 50
                                && pageable.getSort().equals(
                                Sort.by(Sort.Direction.DESC, "createdAt")
                        )
                )
        );
    }

    @Test
    @DisplayName("채널 ID 없이 메시지를 조회하면 예외가 발생한다")
    void findMessagesByChannelIdWithCursor_InvalidRequest() throws Exception {
        // given
        // channelId 파라미터를 전달하지 않는다.

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL));

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.message").value("잘못된 요청 값입니다."))
                .andExpect(jsonPath("$.status").value(400));

        then(messageService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("첨부파일과 함께 메시지를 생성한다")
    void createMessage_Success() throws Exception {
        // given
        UUID authorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();

        MessageCreateRequest request = new MessageCreateRequest(
                authorId,
                "안녕하세요!",
                channelId
        );

        Instant createdAt = Instant.parse("2026-12-26T00:00:00Z");

        UserDto author = new UserDto(
                authorId,
                "김코드",
                "kimcode123@codeit.com",
                null,
                true
        );

        MessageDto response = new MessageDto(
                messageId,
                createdAt,
                createdAt,
                "안녕하세요!",
                channelId,
                author,
                List.of()
        );

        MockMultipartFile messageCreateRequest = new MockMultipartFile(
                "messageCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        MockMultipartFile attachment = new MockMultipartFile(
                "attachments",
                "test.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "첨부파일 내용".getBytes(StandardCharsets.UTF_8)
        );

        given(messageService.create(
                any(MessageCreateRequest.class),
                anyList()
        )).willReturn(response);

        // when
        ResultActions result = mockMvc.perform(multipart(BASE_URL).file(messageCreateRequest).file(attachment));

        // then
        result.andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.content").value("안녕하세요!"))
                .andExpect(jsonPath("$.channelId").value(channelId.toString()))
                .andExpect(jsonPath("$.author.id").value(authorId.toString()))
                .andExpect(jsonPath("$.author.username").value("김코드"))
                .andExpect(jsonPath("$.attachments").isArray());

        then(messageService).should().create(
                argThat(actual ->
                        actual.authorId().equals(authorId)
                                && actual.channelId().equals(channelId)
                                && actual.content().equals("안녕하세요!")
                ),
                argThat(actual ->
                        actual.size() == 1
                                && Objects.equals(actual.get(0).getOriginalFilename(), "test.txt")
                                && Objects.equals(actual.get(0).getContentType(),
                                MediaType.TEXT_PLAIN_VALUE)
                )
        );
    }

    @Test
    @DisplayName("작성자 ID 없이 메시지를 생성하면 예외가 발생한다")
    void createMessage_InvalidRequest() throws Exception {
        // given
        MessageCreateRequest request = new MessageCreateRequest(
                null,
                "안녕하세요!",
                UUID.randomUUID()
        );

        MockMultipartFile messageCreateRequest = new MockMultipartFile(
                "messageCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        // when
        ResultActions result = mockMvc.perform(multipart(BASE_URL).file(messageCreateRequest));

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.message").value("잘못된 요청 값입니다."))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.exceptionType").value("MethodArgumentNotValidException"))
                .andExpect(jsonPath("$.details.authorId").exists());

        then(messageService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("메시지 내용을 수정한다")
    void updateMessage_Success() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();

        MessageUpdateRequest request = new MessageUpdateRequest("수정된 메시지입니다.");

        Instant createdAt = Instant.parse("2026-12-26T00:00:00Z");
        Instant updatedAt = createdAt.plusSeconds(10);

        UserDto author = new UserDto(
                authorId,
                "김코드",
                "kimcode123@codeit.com",
                null,
                true
        );

        MessageDto response = new MessageDto(
                messageId,
                createdAt,
                updatedAt,
                "수정된 메시지입니다.",
                channelId,
                author,
                List.of()
        );

        given(messageService.update(
                eq(messageId),
                any(MessageUpdateRequest.class)
        )).willReturn(response);

        // when
        ResultActions result = mockMvc.perform(
                patch(BASE_URL + "/" + messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request))
        );

        // then
        result.andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.content").value("수정된 메시지입니다."))
                .andExpect(jsonPath("$.channelId").value(channelId.toString()))
                .andExpect(jsonPath("$.author.id").value(authorId.toString()));

        then(messageService).should().update(
                eq(messageId),
                argThat(actual ->
                        actual.newContent().equals(request.newContent())
                )
        );
    }

    @Test
    @DisplayName("1000자를 초과하는 메시지 내용으로 수정하면 예외가 발생한다")
    void updateMessage_InvalidRequest() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();

        MessageUpdateRequest request = new MessageUpdateRequest("a".repeat(1001));

        // when
        ResultActions result = mockMvc.perform(
                patch(BASE_URL + "/" + messageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request))
        );

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.message").value("잘못된 요청 값입니다."))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.exceptionType").value("MethodArgumentNotValidException"))
                .andExpect(jsonPath("$.details.newContent").value(
                        "메시지 내용은 최대 1000자까지 입력할 수 있습니다."
                ));

        then(messageService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("메시지를 삭제한다")
    void deleteMessage_Success() throws Exception {
        // given
        UUID messageId = UUID.randomUUID();

        // when
        ResultActions result = mockMvc.perform(delete(BASE_URL + "/" + messageId));

        // then
        result.andExpect(status().isNoContent())
                .andExpect(content().string(""));

        then(messageService).should().delete(messageId);
    }
}