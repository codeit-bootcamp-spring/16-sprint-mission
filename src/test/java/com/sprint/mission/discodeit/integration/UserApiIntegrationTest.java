package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.fixture.BinaryContentFixture;
import com.sprint.mission.discodeit.fixture.UserFixture;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import jakarta.persistence.EntityManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserApiIntegrationTest {

    // UserController의 @RequestMapping 값과 맞춰주세요.
    private static final String BASE_URL = "/api/users";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EntityManager em;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserStatusRepository userStatusRepository;
    @Autowired
    private BinaryContentRepository binaryContentRepository;

    @Value("${discodeit.storage.local.root-path}")
    private Path storageRoot;

    // ===== 생성 =====

    @Test
    @DisplayName("프로필 이미지와 함께 사용자를 생성하면 DB와 저장소에 반영된다")
    void createUser_success() throws Exception {
        // given
        UserCreateRequest request = new UserCreateRequest("kim", "kim@test.com", "password123");

        // when
        ResultActions result = mockMvc.perform(multipart(BASE_URL)
                .file(jsonPart("userCreateRequest", request))
                .file(profilePart()));

        // then
        result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.username").value("kim"))
                .andExpect(jsonPath("$.email").value("kim@test.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.profile.fileName").value("profile.png"))
                .andExpect(jsonPath("$.online").value(true));
        flushAndClear();

        User saved = userRepository.findByUsername("kim").orElseThrow();
        assertThat(userStatusRepository.existsByUserId(saved.getId())).isTrue();
        assertThat(saved.getProfile()).isNotNull();
        assertThat(Files.exists(storageRoot.resolve(saved.getProfile().getId().toString()))).isTrue();
    }

    @Test
    @DisplayName("이미 사용 중인 이메일로 생성하면 409를 반환한다")
    void createUser_fail_duplicateEmail() throws Exception {
        // given
        saveUser("kim", "kim@test.com");
        flushAndClear();
        UserCreateRequest request = new UserCreateRequest("lee", "kim@test.com", "password123");

        // when
        ResultActions result = mockMvc.perform(multipart(BASE_URL)
                .file(jsonPart("userCreateRequest", request)));

        // then
        result.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"));
        assertThat(userRepository.count()).isEqualTo(1);
    }

    // ===== 수정 =====

    @Test
    @DisplayName("사용자 정보를 수정하면 DB에 반영된다")
    void updateUser_success() throws Exception {
        // given
        UUID userId = saveUser("kim", "kim@test.com").getId();
        flushAndClear();
        UserUpdateRequest request = new UserUpdateRequest("newKim", "new@test.com", "newPassword1");

        // when
        ResultActions result = mockMvc.perform(multipart(HttpMethod.PATCH, BASE_URL + "/{userId}", userId)
                .file(jsonPart("userUpdateRequest", request)));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("newKim"))
                .andExpect(jsonPath("$.email").value("new@test.com"));
        flushAndClear();

        User updated = userRepository.findById(userId).orElseThrow();
        assertThat(updated.getUsername()).isEqualTo("newKim");
        assertThat(updated.getEmail()).isEqualTo("new@test.com");
        assertThat(updated.getPassword()).isEqualTo("newPassword1");
    }

    @Test
    @DisplayName("존재하지 않는 사용자를 수정하면 404를 반환한다")
    void updateUser_fail_notFound() throws Exception {
        // given
        UserUpdateRequest request = new UserUpdateRequest("newKim", null, null);

        // when
        ResultActions result = mockMvc.perform(multipart(HttpMethod.PATCH, BASE_URL + "/{userId}", UUID.randomUUID())
                .file(jsonPart("userUpdateRequest", request)));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    // ===== 삭제 =====

    @Test
    @DisplayName("사용자를 삭제하면 상태 정보와 프로필 메타데이터도 삭제된다")
    void deleteUser_success() throws Exception {
        // given
        BinaryContent profile = binaryContentRepository.save(
                BinaryContentFixture.defaultBinaryContent());
        User user = saveUser("kim", "kim@test.com");
        user.setProfile(profile);
        UUID userId = user.getId();
        UUID profileId = profile.getId();
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(delete(BASE_URL + "/{userId}", userId));

        // then
        result.andExpect(status().isNoContent());
        flushAndClear();

        assertThat(userRepository.existsById(userId)).isFalse();
        assertThat(userStatusRepository.existsByUserId(userId)).isFalse();
        assertThat(binaryContentRepository.existsById(profileId)).isFalse();
    }

    @Test
    @DisplayName("존재하지 않는 사용자를 삭제하면 404를 반환한다")
    void deleteUser_fail_notFound() throws Exception {
        // when
        ResultActions result = mockMvc.perform(delete(BASE_URL + "/{userId}", UUID.randomUUID()));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    // ===== 목록 조회 =====

    @Test
    @DisplayName("사용자 목록을 온라인 상태와 함께 조회한다")
    void findAllUsers_success() throws Exception {
        // given
        saveUser("kim", "kim@test.com");
        saveUser("lee", "lee@test.com");
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[*].username", containsInAnyOrder("kim", "lee")))
                .andExpect(jsonPath("$.content[*].online", containsInAnyOrder(true, true)));
    }

    @Test
    @DisplayName("사용자가 없으면 빈 목록을 반환한다")
    void findAllUsers_fail_emptyList() throws Exception {
        // when
        ResultActions result = mockMvc.perform(get(BASE_URL));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    // ===== 헬퍼 =====

    private User saveUser(String username, String email) {
        User user = userRepository.save(UserFixture.builder().username(username).email(email).build());
        userStatusRepository.save(user.getStatus());
        return user;
    }

    private MockMultipartFile jsonPart(String name, Object value) throws Exception {
        return new MockMultipartFile(
                name, "", MediaType.APPLICATION_JSON_VALUE, objectMapper.writeValueAsBytes(value));
    }

    private MockMultipartFile profilePart() {
        return new MockMultipartFile(
                "profile", "profile.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});
    }

    // 1차 캐시를 비워, 검증할 때 DB에서 다시 읽도록 합니다.
    private void flushAndClear() {
        em.flush();
        em.clear();
    }
}
