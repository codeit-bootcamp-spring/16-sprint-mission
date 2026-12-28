package com.sprint.mission.discodeit.sprint7.slice.controller;

import com.sprint.mission.discodeit.controller.ChannelController;
import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.service.ChannelService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChannelController.class)
@ActiveProfiles("test")
class ChannelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChannelService channelService;

    @Test
    void createPublicChannelReturnsCreatedWithLocationAndChannelDetails() throws Exception {
        var id = UUID.randomUUID();
        var request = new PublicChannelCreateRequest("공지사항", "공지 채널");
        var channel = new ChannelDto(id, ChannelType.PUBLIC, request.name(), request.description(),
                Instant.now(), Instant.now(), null, List.of());
        given(channelService.createPublic(request)).willReturn(channel);

        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"공지사항","description":"공지 채널"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/channels/" + id))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.name").value("공지사항"))
                .andExpect(jsonPath("$.description").value("공지 채널"));

        then(channelService).should().createPublic(request);
    }

    @Test
    void nameOver100CharactersReturnsBadRequestBeforeServiceCall() throws Exception {
        String name = "a".repeat(101);

        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","description":"공지 채널"}
                                """.formatted(name)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("name: 채널 이름은 100자 이하여야 합니다."))
                .andExpect(jsonPath("$.exceptionType").value("MethodArgumentNotValidException"))
                .andExpect(jsonPath("$.status").value(400));

        then(channelService).shouldHaveNoInteractions();
    }
}
