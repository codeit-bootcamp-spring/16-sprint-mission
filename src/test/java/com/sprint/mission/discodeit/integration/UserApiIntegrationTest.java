package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import jakarta.persistence.EntityManager;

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

import java.io.InputStream;
import java.util.UUID;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserStatusRepository userStatusRepository;

    @Autowired
    private BinaryContentRepository binaryContentRepository;

    @Autowired
    private BinaryContentStorage storage;

    @Test
    @DisplayName("유저를 생성하면 유저, 상태, 프로필이 저장된다")
    void create_user_success() throws Exception {
        // given
        byte[] bytes = {1, 2, 3};

        // when
        mvc.perform(multipart("/api/users")
                        .file(jsonPart("userCreateRequest",
                                new UserDto.CreateRequest("user1", "user1@example.com", "password1!")))
                        .file(new MockMultipartFile("profile", "photo.png", MediaType.IMAGE_PNG_VALUE, bytes)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("user1"))
                .andExpect(jsonPath("$.email").value("user1@example.com"))
                .andExpect(jsonPath("$.profile.fileName").value("photo.png"))
                .andExpect(jsonPath("$.online").value(true))
                .andExpect(jsonPath("$.password").doesNotExist());
        flushAndClear();

        // then
        User saved = userRepository.findByUsername("user1").orElseThrow();
        assertEquals("user1@example.com", saved.getEmail());
        assertTrue(userStatusRepository.findByUserId(saved.getId()).isPresent());
        try (InputStream file = storage.get(saved.getProfile().getId())) {
            assertArrayEquals(bytes, file.readAllBytes());
        }
    }

    @Test
    @DisplayName("이미 사용 중인 email로는 유저를 생성할 수 없다")
    void create_user_duplicate_email_fail() throws Exception {
        // given
        saveUser("user1");
        flushAndClear();

        // when
        mvc.perform(multipart("/api/users")
                        .file(jsonPart("userCreateRequest",
                                new UserDto.CreateRequest("user2", "user1@example.com", "password1!"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER"));

        // then
        assertEquals(1, userRepository.count());
    }

    @Test
    @DisplayName("유저를 수정하면 보낸 값만 바뀌고 이전 프로필은 삭제된다")
    void update_user_success() throws Exception {
        // given
        User user = saveUser("user1");
        UUID oldProfileId = user.getProfile().getId();
        flushAndClear();

        // when
        mvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", user.getId())
                        .file(jsonPart("userUpdateRequest", new UserDto.UpdateRequest("newUser", null, null)))
                        .file(new MockMultipartFile("profile", "new.png", MediaType.IMAGE_PNG_VALUE, new byte[]{9})))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.username").value("newUser"))
                .andExpect(jsonPath("$.email").value("user1@example.com"))
                .andExpect(jsonPath("$.profile.fileName").value("new.png"));
        flushAndClear();

        // then
        User updated = userRepository.findById(user.getId()).orElseThrow();
        assertEquals("newUser", updated.getUsername());
        assertEquals("user1@example.com", updated.getEmail());
        assertEquals("new.png", updated.getProfile().getFileName());
        assertFalse(binaryContentRepository.existsById(oldProfileId));
    }

    @Test
    @DisplayName("다른 유저가 사용 중인 username으로는 수정할 수 없다")
    void update_user_duplicate_username_fail() throws Exception {
        // given
        User user = saveUser("user1");
        saveUser("user2");
        flushAndClear();

        // when
        mvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", user.getId())
                        .file(jsonPart("userUpdateRequest", new UserDto.UpdateRequest("user2", null, null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER"));
        flushAndClear();

        // then
        assertEquals("user1", userRepository.findById(user.getId()).orElseThrow().getUsername());
    }

    @Test
    @DisplayName("유저를 삭제하면 상태와 프로필도 함께 삭제된다")
    void delete_user_success() throws Exception {
        // given
        User user = saveUser("user1");
        flushAndClear();

        // when
        mvc.perform(delete("/api/users/{userId}", user.getId()))
                .andExpect(status().isNoContent());
        flushAndClear();

        // then
        assertFalse(userRepository.existsById(user.getId()));
        assertFalse(userStatusRepository.existsById(user.getUserStatus().getId()));
        assertFalse(binaryContentRepository.existsById(user.getProfile().getId()));
    }

    @Test
    @DisplayName("존재하지 않는 유저는 삭제할 수 없다")
    void delete_user_not_found_fail() throws Exception {
        mvc.perform(delete("/api/users/{userId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("저장된 모든 유저를 조회한다")
    void get_users_success() throws Exception {
        // given
        saveUser("user1");
        saveUser("user2");
        flushAndClear();

        // when, then
        mvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                // 정렬을 지정하지 않은 조회라 순서와 상관없이 찾는다
                .andExpect(jsonPath("$[?(@.username == 'user1')].email").value("user1@example.com"))
                .andExpect(jsonPath("$[?(@.username == 'user2')].profile.fileName").value("user2.png"));
    }

    @Test
    @DisplayName("저장된 유저가 없으면 빈 목록을 조회한다")
    void get_users_empty_success() throws Exception {
        mvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private MockMultipartFile jsonPart(String name, Object request) {
        return new MockMultipartFile(name, null, MediaType.APPLICATION_JSON_VALUE, mapper.writeValueAsBytes(request));
    }

    private User saveUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPassword("password1!");
        user.setProfile(new BinaryContent(username + ".png", 1L, MediaType.IMAGE_PNG_VALUE));
        user.addUserStatus(new UserStatus());
        return userRepository.save(user);
    }

    // 준비한 데이터나 요청 결과를 DB에 반영하고, 메모리에 남은 객체가 아닌 DB의 값을 읽도록 비운다
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
