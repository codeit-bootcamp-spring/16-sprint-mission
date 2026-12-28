package com.sprint.mission.discodeit.controller;


import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.channel.FindAllChannelsRequest;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.service.ChannelService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChannelController.class)
public class ChannelControllerTest {
    private static final String BASE_URL = "/api/channels";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ChannelService channelService;

    @Test
    @DisplayName("유효한 정보로 공개 채널을 생성한다")
    void createPublicChannel_Success() throws Exception {
        // given
        PublicChannelCreateRequest request = new PublicChannelCreateRequest(
                "위클리 페이퍼",
                "매주 위클리 페이퍼 토픽을 제공하는 채널입니다."
        );
        UUID channelId = UUID.randomUUID();

        ChannelDto response = new ChannelDto(channelId,
                ChannelType.PUBLIC,
                "위클리 페이퍼",
                "매주 위클리 페이퍼 토픽을 제공하는 채널입니다.",
                List.of(),
                null);

        given(channelService.createPublic(any(PublicChannelCreateRequest.class))).willReturn(
                response);

        // when
        ResultActions result = mockMvc.perform(post(
                BASE_URL + "/public").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(request)));

        // then
        result.andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(channelId.toString()))
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("위클리 페이퍼"))
                .andExpect(jsonPath("$.description").value("매주 위클리 페이퍼 토픽을 제공하는 채널입니다."))
                .andExpect(jsonPath("$.participants").isArray())
                .andExpect(jsonPath("$.participants", hasSize(0)));

        then(channelService).should()
                .createPublic(argThat(actual -> actual.name().equals(request.name())
                        && actual.description().equals(request.description())));
    }

    @Test
    @DisplayName("유효한 참여자 ID로 비공개 채널을 생성한다")
    void createPrivateChannel_Success() throws Exception {
        // given
        List<UUID> participantIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(participantIds);
        UUID channelId = UUID.randomUUID();

        ChannelDto response = new ChannelDto(channelId,
                ChannelType.PRIVATE,
                null,
                null,
                List.of(),
                null);

        given(channelService.createPrivate(any(PrivateChannelCreateRequest.class))).willReturn(
                response);

        // when
        ResultActions result = mockMvc.perform(post(
                BASE_URL + "/private").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(request)));

        // then
        result.andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(channelId.toString()))
                .andExpect(jsonPath("$.type").value("PRIVATE"))
                .andExpect(jsonPath("$.participants").isArray());

        then(channelService).should()
                .createPrivate(argThat(actual -> actual.participantIds().equals(participantIds)));
    }

    @Test
    @DisplayName("공개 채널 정보를 수정한다")
    void updatePublicChannel_Success() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        PublicChannelUpdateRequest request = new PublicChannelUpdateRequest(
                "수정된 위클리 페이퍼",
                "수정된 채널 설명입니다."
        );

        ChannelDto response = new ChannelDto(channelId,
                ChannelType.PUBLIC,
                "수정된 위클리 페이퍼",
                "수정된 채널 설명입니다.",
                List.of(),
                null);

        given(channelService.update(eq(channelId), any(PublicChannelUpdateRequest.class))).willReturn(response);

        // when
        ResultActions result = mockMvc.perform(patch(BASE_URL + "/" + channelId).contentType(
                MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsBytes(request)));

        // then
        result.andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(channelId.toString()))
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("수정된 위클리 페이퍼"))
                .andExpect(jsonPath("$.description").value("수정된 채널 설명입니다."));

        then(channelService).should()
                .update(eq(channelId),
                        argThat(actual -> actual.newName().equals(request.newName())
                                && actual.newDescription().equals(request.newDescription())));
    }

    @Test
    @DisplayName("사용자 ID로 채널 목록을 조회한다")
    void findAllChannels_Success() throws Exception {
        // given
        UUID userId = UUID.randomUUID(); UUID channelId = UUID.randomUUID();

        ChannelDto channelDto = new ChannelDto(channelId,
                ChannelType.PUBLIC,
                "위클리 페이퍼",
                "매주 위클리 페이퍼 토픽을 제공하는 채널입니다.",
                List.of(),
                null);

        PageResponse<ChannelDto> response = new PageResponse<>(List.of(channelDto),
                null,
                50,
                false,
                1L);

        given(channelService.findAllByUserId(any(FindAllChannelsRequest.class), any(Pageable.class))).willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL).param("userId", userId.toString()));

        // then
        result.andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(channelId.toString()))
                .andExpect(jsonPath("$.content[0].type").value("PUBLIC"))
                .andExpect(jsonPath("$.content[0].name").value("위클리 페이퍼"))
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.totalElements").value(1));

        then(channelService).should()
                .findAllByUserId(argThat(actual -> actual.userId().equals(userId)),
                        argThat(pageable -> pageable.getPageNumber() == 0 &&
                                pageable.getPageSize() == 50 && pageable.getSort()
                                .equals(Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    @Test
    @DisplayName("채널을 삭제한다")
    void deleteChannel_Success() throws Exception {
        // given
        UUID channelId = UUID.randomUUID();

        // when
        ResultActions result = mockMvc.perform(delete(BASE_URL + "/" + channelId));

        // then
        result.andExpect(status().isNoContent()).andExpect(content().string(""));

        then(channelService).should().delete(channelId);
    }

    @Test
    @DisplayName("유효하지 않은 정보로 공개 채널을 생성하면 예외가 발생한다")
    void createPublicChannel_InvalidRequest() throws Exception {
        // given
        PublicChannelCreateRequest request = new PublicChannelCreateRequest("", "");

        // when
        ResultActions result = mockMvc.perform(post(
                BASE_URL + "/public").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(request)));

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.message").value("잘못된 요청 값입니다."))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.exceptionType").value("MethodArgumentNotValidException"))
                .andExpect(jsonPath("$.details.name").exists())
                .andExpect(jsonPath("$.details.description").exists());

        then(channelService).shouldHaveNoInteractions();
    }
}