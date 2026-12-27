package com.sprint.mission.discodeit.controller;

import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.request.*;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.service.MessageService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MessageController.class)
@ActiveProfiles("test")
class MessageControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean MessageService service;
    private final UUID id = UUID.randomUUID();
    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private MessageDto dto() {
        return new MessageDto(id, Instant.parse("2026-01-01T00:00:00Z"), null, "hello", channelId, null, List.of());
    }

    @Test void createReturnsMessageJson() throws Exception {
        given(service.create(new MessageCreateRequest("hello", channelId, authorId), List.of())).willReturn(dto());
        String json = "{\"content\":\"hello\",\"channelId\":\"" + channelId + "\",\"authorId\":\"" + authorId + "\"}";
        mvc.perform(multipart("/api/messages").file(new MockMultipartFile("messageCreateRequest", "",
                "application/json", json.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.content").value("hello"))
                .andExpect(jsonPath("$.channelId").value(channelId.toString()));
    }

    @Test void createRejectsBlankContent() throws Exception {
        mvc.perform(multipart("/api/messages").file(new MockMultipartFile("messageCreateRequest", "",
                "application/json", "{\"content\":\" \"}".getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        then(service).shouldHaveNoInteractions();
    }

    @Test void updateReturnsMessageJson() throws Exception {
        given(service.update(id, new MessageUpdateRequest("hello"))).willReturn(dto());
        mvc.perform(patch("/api/messages/{id}", id).contentType("application/json").content("{\"newContent\":\"hello\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test void updateReturnsNotFound() throws Exception {
        given(service.update(eq(id), any())).willThrow(new MessageNotFoundException(id));
        mvc.perform(patch("/api/messages/{id}", id).contentType("application/json").content("{\"newContent\":\"hello\"}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test void deleteReturnsNoContent() throws Exception {
        mvc.perform(delete("/api/messages/{id}", id)).andExpect(status().isNoContent());
        then(service).should().delete(id);
    }

    @Test void deleteReturnsNotFound() throws Exception {
        willThrow(new MessageNotFoundException(id)).given(service).delete(id);
        mvc.perform(delete("/api/messages/{id}", id)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MESSAGE_NOT_FOUND"));
    }

    @Test void listPassesDefaultPageAndReturnsCursor() throws Exception {
        MessageDto message = dto();
        Pageable pageable = PageRequest.of(0, 50, Sort.by("createdAt").descending());
        given(service.findAllByChannelId(channelId, null, pageable))
                .willReturn(new PageResponse<>(List.of(message), message.createdAt(), 50, false, null));
        mvc.perform(get("/api/messages").param("channelId", channelId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.nextCursor").value(message.createdAt().toString()))
                .andExpect(jsonPath("$.hasNext").value(false));
        then(service).should().findAllByChannelId(channelId, null, pageable);
    }

    @Test void listReturnsEmptyPage() throws Exception {
        given(service.findAllByChannelId(eq(channelId), isNull(), any()))
                .willReturn(new PageResponse<>(List.of(), null, 50, false, null));
        mvc.perform(get("/api/messages").param("channelId", channelId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.hasNext").value(false));
    }
}
