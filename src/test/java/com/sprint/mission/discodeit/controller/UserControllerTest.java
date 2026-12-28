package com.sprint.mission.discodeit.controller;


import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import java.util.List;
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
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
public class UserControllerTest {
    private static final String BASE_URL = "/api/users";
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserStatusService userStatusService;

    @Test
    @DisplayName("사용자 목록을 생성일 내림차순으로 조회한다")
    void findAllUser_Success() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        UserDto userDto = new UserDto(
                userId,
                "김코드",
                "kimcode123@codeit.com",
                null,
                true
        );

        PageResponse<UserDto> response = new PageResponse<>(
                List.of(userDto),
                null,
                50,
                false,
                1L
        );

        given(userService.findAll(isNull(), any(Pageable.class)))
                .willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL));

        // then
        result.andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(userId.toString()))
                .andExpect(jsonPath("$.content[0].username").value("김코드"))
                .andExpect(jsonPath("$.content[0].email").value("kimcode123@codeit.com"))
                .andExpect(jsonPath("$.content[0].online").value(true))
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.totalElements").value(1));

        then(userService).should().findAll(
                isNull(),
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
    @DisplayName("잘못된 cursor 형식으로 사용자 목록을 조회하면 예외가 발생한다")
    void findAllUser_InvalidCursor() throws Exception {
        // given
        String invalidCursor = "invalid-date";

        // when
        ResultActions result = mockMvc.perform(
                get(BASE_URL)
                        .param("cursor", invalidCursor)
        );

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.message").value("잘못된 요청 값입니다."))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.exceptionType").value("MethodArgumentTypeMismatchException"))
                .andExpect(jsonPath("$.details.cursor").exists());

        then(userService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("유효한 사용자 정보로 사용자를 생성한다")
    void createUser_Success() throws Exception {
        // given
        UserCreateRequest request = new UserCreateRequest(
                "김코드",
                "kimcode123@codeit.com",
                "asdfqwer!"
        );

        UUID userId = UUID.randomUUID();

        UserDto response = new UserDto(
                userId,
                "김코드",
                "kimcode123@codeit.com",
                null,
                false
        );

        MockMultipartFile userCreateRequest = new MockMultipartFile(
                "userCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        given(userService.create(any(UserCreateRequest.class), isNull()))
                .willReturn(response);

        // when
        ResultActions result = mockMvc.perform(multipart(BASE_URL).file(userCreateRequest));

        // then
        result.andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.username").value("김코드"))
                .andExpect(jsonPath("$.email").value("kimcode123@codeit.com"))
                .andExpect(jsonPath("$.online").value(false));

        then(userService).should().create(
                argThat(actual ->
                        actual.username().equals(request.username())
                                && actual.email().equals(request.email())
                                && actual.password().equals(request.password())
                ),
                isNull()
        );
    }
    @Test
    @DisplayName("유효하지 않은 사용자 정보로 사용자를 생성하면 예외가 발생한다")
    void createUser_InvalidRequest() throws Exception {
        // given
        UserCreateRequest request = new UserCreateRequest(
                "",
                "invalid-email",
                "123"
        );

        MockMultipartFile userCreateRequest = new MockMultipartFile(
                "userCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        // when
        ResultActions result = mockMvc.perform(
                multipart(BASE_URL)
                        .file(userCreateRequest)
        );

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"))
                .andExpect(jsonPath("$.message").value("잘못된 요청 값입니다."))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.exceptionType").value("MethodArgumentNotValidException"))
                .andExpect(jsonPath("$.details.username").exists())
                .andExpect(jsonPath("$.details.email").exists())
                .andExpect(jsonPath("$.details.password").exists());

        then(userService).shouldHaveNoInteractions();
    }
}