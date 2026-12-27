package com.sprint.mission.discodeit.controller;

import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.*;
import com.sprint.mission.discodeit.exception.user.*;
import com.sprint.mission.discodeit.service.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
@ActiveProfiles("test")
class UserControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean UserService service;
    @MockitoBean UserStatusService userStatusService;
    private final UUID id = UUID.randomUUID();
    private UserDto dto() { return new UserDto(id, "tester", "tester@test.com", null, true); }
    private MockMultipartFile json(String name, String json) {
        return new MockMultipartFile(name, "", "application/json", json.getBytes(StandardCharsets.UTF_8));
    }

    @Test void createReturnsCreatedUserJson() throws Exception {
        UserCreateRequest request = new UserCreateRequest("tester", "tester@test.com", "password");
        given(service.create(request, Optional.empty())).willReturn(dto());
        mvc.perform(multipart("/api/users").file(json("userCreateRequest",
                """ 
                {"username":"tester","email":"tester@test.com","password":"password"}
                """)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.username").value("tester"))
                .andExpect(jsonPath("$.password").doesNotExist());
        then(service).should().create(request, Optional.empty());
    }

    @Test void createRejectsInvalidFieldsBeforeCallingService() throws Exception {
        mvc.perform(multipart("/api/users").file(json("userCreateRequest",
                """
                {"username":"","email":"invalid","password":""}
                """)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.fieldErrors").isArray());
        then(service).shouldHaveNoInteractions();
    }

    @Test void updatePassesIdAndOptionalProfile() throws Exception {
        UserUpdateRequest request = new UserUpdateRequest("tester", null, null);
        given(service.update(id, request, Optional.empty())).willReturn(dto());
        mvc.perform(multipart(HttpMethod.PATCH, "/api/users/{id}", id)
                .file(json("userUpdateRequest", "{\"newUsername\":\"tester\"}")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("tester"));
        then(service).should().update(id, request, Optional.empty());
    }

    @Test void updateReturnsNotFoundErrorJson() throws Exception {
        given(service.update(eq(id), any(), eq(Optional.empty()))).willThrow(new UserNotFoundException(id));
        mvc.perform(multipart(HttpMethod.PATCH, "/api/users/{id}", id)
                .file(json("userUpdateRequest", "{\"newUsername\":\"tester\"}")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test void deleteReturnsNoContent() throws Exception {
        mvc.perform(delete("/api/users/{id}", id)).andExpect(status().isNoContent())
                .andExpect(content().string(""));
        then(service).should().delete(id);
    }

    @Test void deleteReturnsNotFound() throws Exception {
        willThrow(new UserNotFoundException(id)).given(service).delete(id);
        mvc.perform(delete("/api/users/{id}", id)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test void listReturnsUserArray() throws Exception {
        given(service.findAll()).willReturn(List.of(dto()));
        mvc.perform(get("/api/users")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()));
    }

    @Test void listReturnsEmptyArray() throws Exception {
        given(service.findAll()).willReturn(List.of());
        mvc.perform(get("/api/users")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }
}
