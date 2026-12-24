package com.sprint.mission.discodeit.config.web;

import com.sprint.mission.discodeit.controller.UserController;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 실제 MVC 설정을 통해 인터셉터가 실행되는지 확인합니다.
 * 서비스 호출 시점의 MDC와 응답 헤더를 비교하고 요청이 끝난 뒤의 상태도 검증합니다.
 */
@WebMvcTest(UserController.class)
@ActiveProfiles("test")
@DisplayName("MDC 요청 로깅 인터셉터 테스트")
class MDCLoggingInterceptorTest {

    private static final String HEADER = "Discodeit-Request-ID";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MDCLoggingInterceptor interceptor;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserStatusService userStatusService;

    /** 응답이 완료되면 MDC가 정리되므로 서비스 호출 중에 요청 정보를 확인합니다. */
    @Test
    @DisplayName("서버가 발급한 UUID가 MDC와 응답 헤더에 일치하고 URL에서 쿼리 문자열은 제외된다")
    void preHandle_exposesRequestContextAndMatchingResponseId() throws Exception {
        // Given - 람다 안에서 읽은 ID를 응답이 끝난 뒤에도 비교할 수 있도록 보관한다.
        AtomicReference<String> loggedId = new AtomicReference<>();
        given(userService.readAllUser()).willAnswer(invocation -> {
            loggedId.set(MDC.get("requestId"));
            assertThat(MDC.get("requestMethod")).isEqualTo("GET");
            assertThat(MDC.get("requestUrl")).isEqualTo("http://localhost/api/users");
            return List.of();
        });

        // When - 클라이언트가 보낸 헤더를 그대로 사용하지 않는지 확인하기 위해 임의의 값을 넣는다.
        String responseId = mockMvc.perform(get("/api/users?filter=private").header(HEADER, "client-id"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader(HEADER);

        // Then - 서버가 발급한 버전 4 UUID가 서비스와 클라이언트 양쪽에서 일치해야 한다.
        assertThat(responseId).isNotBlank().isEqualTo(loggedId.get());
        assertThat(UUID.fromString(responseId).version()).isEqualTo(4);
        assertRequestContextRemoved();
    }

    /** 같은 URL에서 같은 오류가 반복되어도 각각의 요청을 구분할 수 있어야 합니다. */
    @Test
    @DisplayName("잘못된 사용자 ID로 두 번 요청하면 각각 다른 요청 ID와 400을 반환한다")
    void invalidRequest_returnsDistinctIdsAndClearsContext() throws Exception {
        // Given - UUID로 변환할 수 없는 경로 변수를 전달한다.
        String first = mockMvc.perform(delete("/api/users/invalid"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getHeader(HEADER);
        assertRequestContextRemoved();

        // When - 같은 스레드에서 동일한 요청을 한 번 더 보낸다.
        String second = mockMvc.perform(delete("/api/users/invalid"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getHeader(HEADER);

        // Then - 오류 응답마다 독립적인 UUID가 발급되고 요청 정보는 남지 않는다.
        assertThat(UUID.fromString(second)).isNotEqualTo(UUID.fromString(first));
        assertRequestContextRemoved();
    }

    /** 인터셉터가 직접 등록하지 않은 MDC 항목은 다른 로깅 구성 요소가 계속 사용할 수 있습니다. */
    @Test
    @DisplayName("요청 완료 시 다른 구성 요소의 MDC 값은 유지한다")
    void afterCompletion_preservesUnrelatedMdcEntries() throws Exception {
        // Given - 다른 구성 요소가 먼저 기록한 값을 준비한다.
        try (MDC.MDCCloseable ignored = MDC.putCloseable("testTrace", "keep")) {
            given(userService.readAllUser()).willReturn(List.of());

            // When - 정상 요청을 끝까지 처리한다.
            mockMvc.perform(get("/api/users")).andExpect(status().isOk());

            // Then - 인터셉터가 등록한 세 키만 제거되어야 한다.
            assertRequestContextRemoved();
            assertThat(MDC.get("testTrace")).isEqualTo("keep");
        }
    }

    /** 동일한 요청 객체로 비동기 처리 시작과 MVC 재디스패치의 콜백 순서를 재현합니다. */
    @Test
    @DisplayName("비동기 처리 시작 시 MDC를 정리하고 재디스패치 시 최초 ID를 복원한다")
    void asyncRedispatch_restoresOriginalRequestId() {
        // Given - 최초 요청에서 발급한 ID를 응답 헤더로 확인한다.
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/users");
        MockHttpServletResponse response = new MockHttpServletResponse();
        Object handler = new Object();
        try {
            interceptor.preHandle(request, response, handler);
            String first = response.getHeader(HEADER);
            assertThat(first).isNotBlank().isEqualTo(MDC.get("requestId"));

            // When - 원래 스레드의 MDC를 정리한 뒤 같은 요청을 다시 처리한다.
            interceptor.afterConcurrentHandlingStarted(request, response, handler);
            assertRequestContextRemoved();
            interceptor.preHandle(request, response, handler);

            // Then - 같은 요청의 ID가 복원되고 응답 헤더도 중복되지 않는다.
            assertThat(MDC.get("requestId")).isEqualTo(first);
            assertThat(MDC.get("requestMethod")).isEqualTo("POST");
            assertThat(MDC.get("requestUrl")).isEqualTo("http://localhost/api/users");
            assertThat(response.getHeaders(HEADER)).containsExactly(first);
        } finally {
            interceptor.afterCompletion(request, response, handler, null);
        }
        assertRequestContextRemoved();
    }

    /** 다음 요청에 이전 요청 정보가 섞이지 않도록 세 키가 모두 제거됐는지 확인합니다. */
    private void assertRequestContextRemoved() {
        assertThat(MDC.get("requestId")).isNull();
        assertThat(MDC.get("requestMethod")).isNull();
        assertThat(MDC.get("requestUrl")).isNull();
    }
}
