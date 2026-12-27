package com.sprint.mission.discodeit.controller;

import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.request.*;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.service.ChannelService;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ChannelController.class)
@ActiveProfiles("test")
class ChannelControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean ChannelService service;
    private final UUID id = UUID.randomUUID();
    private ChannelDto dto(ChannelType type) {
        return new ChannelDto(id, type, "general", "notice", List.of(), null);
    }

    @Test void createPublicReturnsChannelJson() throws Exception {
        given(service.create(new PublicChannelCreateRequest("general", "notice"))).willReturn(dto(ChannelType.PUBLIC));
        mvc.perform(post("/api/channels/public").contentType("application/json")
                .content("{\"name\":\"general\",\"description\":\"notice\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.type").value("PUBLIC"))
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test void createPublicRejectsBlankName() throws Exception {
        mvc.perform(post("/api/channels/public").contentType("application/json").content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        then(service).shouldHaveNoInteractions();
    }

    @Test void createPrivatePassesParticipants() throws Exception {
        given(service.create(new PrivateChannelCreateRequest(List.of(id)))).willReturn(dto(ChannelType.PRIVATE));
        mvc.perform(post("/api/channels/private").contentType("application/json")
                .content("{\"participantIds\":[\"" + id + "\"]}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.type").value("PRIVATE"));
        then(service).should().create(new PrivateChannelCreateRequest(List.of(id)));
    }

    @Test void createPrivateRejectsEmptyParticipants() throws Exception {
        mvc.perform(post("/api/channels/private").contentType("application/json").content("{\"participantIds\":[]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        then(service).shouldHaveNoInteractions();
    }

    @Test void updateReturnsChangedChannel() throws Exception {
        given(service.update(id, new PublicChannelUpdateRequest("general", null))).willReturn(dto(ChannelType.PUBLIC));
        mvc.perform(patch("/api/channels/{id}", id).contentType("application/json")
                .content("{\"newName\":\"general\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("general"));
    }

    @Test void updateReturnsNotFound() throws Exception {
        given(service.update(eq(id), any())).willThrow(new ChannelNotFoundException(id));
        mvc.perform(patch("/api/channels/{id}", id).contentType("application/json")
                .content("{\"newName\":\"general\"}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }

    @Test void deleteReturnsNoContent() throws Exception {
        mvc.perform(delete("/api/channels/{id}", id)).andExpect(status().isNoContent());
        then(service).should().delete(id);
    }

    @Test void deleteReturnsNotFound() throws Exception {
        willThrow(new ChannelNotFoundException(id)).given(service).delete(id);
        mvc.perform(delete("/api/channels/{id}", id)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHANNEL_NOT_FOUND"));
    }
}
