package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.UserService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserIntegrationTest {

  @Autowired
  private MockMvc mockMvc;
  @Autowired
  private ObjectMapper objectMapper;
  @Autowired
  private UserService userService;
  @Autowired
  private UserRepository userRepository;

  @Test
  @DisplayName("사용자 생성 성공 - 프로필 이미지와 함께 DB에 저장된다")
  void create_success() throws Exception {
    // given
    UserCreateRequest request = new UserCreateRequest("jiseop", "jiseop@test.com", "password");
    MockMultipartFile profile =
        new MockMultipartFile("profile", "profile.png", "image/png", "image".getBytes());

    // when & then
    mockMvc.perform(multipart("/api/users")
            .file(jsonPart("userCreateRequest", request))
            .file(profile))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").exists())
        .andExpect(jsonPath("$.username").value("jiseop"))
        .andExpect(jsonPath("$.profile.fileName").value("profile.png"))
        .andExpect(jsonPath("$.online").value(true));
    assertThat(userRepository.existsByUsername("jiseop")).isTrue();
  }

  @Test
  @DisplayName("사용자 생성 실패 - 이미 사용 중인 이메일이면 400")
  void create_fail_duplicateEmail() throws Exception {
    // given
    createUser("jiseop");
    UserCreateRequest request = new UserCreateRequest("other", "jiseop@test.com", "password");

    // when & then
    mockMvc.perform(multipart("/api/users")
            .file(jsonPart("userCreateRequest", request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("DUPLICATE_USER"))
        .andExpect(jsonPath("$.details.email").value("jiseop@test.com"));
  }

  @Test
  @DisplayName("사용자 수정 성공")
  void update_success() throws Exception {
    // given
    UserDto user = createUser("jiseop");
    UserUpdateRequest request = new UserUpdateRequest("new", "new@test.com", null);

    // when & then
    mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", user.id())
            .file(jsonPart("userUpdateRequest", request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username").value("new"))
        .andExpect(jsonPath("$.email").value("new@test.com"));
  }

  @Test
  @DisplayName("사용자 수정 실패 - 존재하지 않는 사용자면 404")
  void update_fail_userNotFound() throws Exception {
    // given
    UserUpdateRequest request = new UserUpdateRequest("new", "new@test.com", null);

    // when & then
    mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", UUID.randomUUID())
            .file(jsonPart("userUpdateRequest", request)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
  }

  @Test
  @DisplayName("사용자 삭제 성공 - DB에서도 삭제된다")
  void delete_success() throws Exception {
    // given
    UserDto user = createUser("jiseop");

    // when & then
    mockMvc.perform(delete("/api/users/{userId}", user.id()))
        .andExpect(status().isNoContent());
    assertThat(userRepository.existsByUsername("jiseop")).isFalse();
  }

  @Test
  @DisplayName("사용자 삭제 실패 - 존재하지 않는 사용자면 404")
  void delete_fail_userNotFound() throws Exception {
    mockMvc.perform(delete("/api/users/{userId}", UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
  }

  @Test
  @DisplayName("사용자 목록 조회 성공")
  void findAll_success() throws Exception {
    // given
    createUser("user1");
    createUser("user2");

    // when & then
    mockMvc.perform(get("/api/users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));
  }

  @Test
  @DisplayName("사용자 목록 조회 - 사용자가 없으면 빈 목록을 반환한다")
  void findAll_empty() throws Exception {
    mockMvc.perform(get("/api/users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
  }

  private UserDto createUser(String username) {
    return userService.create(
        new UserCreateRequest(username, username + "@test.com", "password"), Optional.empty());
  }

  private MockMultipartFile jsonPart(String name, Object value) {
    return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
        objectMapper.writeValueAsBytes(value));
  }
}
