package com.sprint.mission.discodeit.config;

import com.sprint.mission.discodeit.controller.AuthController;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.AuthService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@ActiveProfiles("test")
class MDCLoggingInterceptorTest {

    @MockitoBean
    private AuthService authService;

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("요청 정보가 처리 중 MDC에 담기고, 실패한 요청이어도 헤더에 ID가 남고 MDC는 비워진다")
    void mdc_is_set_during_request_and_cleared_after() throws Exception {
        // given
        Map<String, String> mdcDuringRequest = new HashMap<>();
        given(authService.login(any(UserDto.LoginRequest.class))).willAnswer(invocation -> {
            mdcDuringRequest.putAll(MDC.getCopyOfContextMap());
            throw new UserNotFoundException(Map.of());
        });

        // when
        String requestId = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"user1\",\"password\":\"password1!\"}"))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getHeader("Discodeit-Request-ID");

        // then
        assertTrue(requestId != null && requestId.matches("[0-9a-f]{8}"));
        assertEquals(requestId, mdcDuringRequest.get("requestId"));
        assertEquals("POST", mdcDuringRequest.get("requestMethod"));
        assertEquals("/api/auth/login", mdcDuringRequest.get("requestUrl"));

        assertNull(MDC.get("requestId"));
        assertNull(MDC.get("requestMethod"));
        assertNull(MDC.get("requestUrl"));
    }
}
