package com.sprint.mission.discodeit.sprint7.slice.controller;

import com.sprint.mission.discodeit.controller.MessageController;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.MessageUpdateRequest;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.service.MessageService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MessageController.class)
@ActiveProfiles("test")
class MessageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MessageService messageService;

    @Test
    void updateCombinesPathIdAndNewContentAndReturnsUpdatedMessage() throws Exception {
        var id = UUID.randomUUID();
        var channelId = UUID.randomUUID();
        var request = new MessageUpdateRequest(id, "수정된 메시지");
        var message = new MessageDto(id, Instant.now(), Instant.now(), request.content(),
                channelId, null, List.of());
        given(messageService.update(request)).willReturn(message);

        mockMvc.perform(patch("/api/messages/{messageId}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent":"수정된 메시지"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.content").value("수정된 메시지"))
                .andExpect(jsonPath("$.channelId").value(channelId.toString()));

        then(messageService).should().update(request);
    }

    @Test
    void missingMessageReturnsNotFoundWithTraceId() throws Exception {
        var id = UUID.randomUUID();
        var request = new MessageUpdateRequest(id, "수정된 메시지");
        String reason = "Message with id " + id + " not found";
        given(messageService.update(request)).willThrow(new ResourceNotFoundException(reason));

        mockMvc.perform(patch("/api/messages/{messageId}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newContent":"수정된 메시지"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value(reason))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.exceptionType").value("ResourceNotFoundException"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(result -> jsonPath("$.traceId")
                        .value(result.getResponse().getHeader("X-Trace-Id")).match(result));

        then(messageService).should().update(request);
    }
}
