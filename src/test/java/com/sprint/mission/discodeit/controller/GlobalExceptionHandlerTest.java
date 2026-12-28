package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.service.ChannelService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new ChannelController(mock(ChannelService.class)))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void 한_필드가_여러_검증에_걸려도_필드별_메시지를_모두_담아_400을_응답한다() throws Exception {
        String name = " ".repeat(101);

        mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.name").value(containsString("비워 둘 수 없습니다.")))
                .andExpect(jsonPath("$.details.name").value(containsString("100")))
                .andExpect(jsonPath("$.details.description").exists());
    }
}
