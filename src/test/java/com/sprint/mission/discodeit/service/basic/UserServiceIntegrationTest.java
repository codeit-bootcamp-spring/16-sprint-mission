package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserServiceIntegrationTest {

    @TempDir
    static Path storageRoot;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserStatusRepository userStatusRepository;

    @Autowired
    private BinaryContentStorage storage;

    @Autowired
    private EntityManager entityManager;

    @DynamicPropertySource
    static void storageProperties(DynamicPropertyRegistry registry) {
        registry.add("discodeit.storage.local.root-path", () -> storageRoot.toString());
    }

    @Test
    @DisplayName("유저를 생성하면 UserStatus와 프로필도 함께 저장된다")
    void create_saves_user_status_and_profile() throws IOException {
        // given
        byte[] bytes = {1, 2, 3};
        UserDto.CreateRequest request =
                new UserDto.CreateRequest("김지태", "user@example.com", "password1!");
        BinaryContentDto.Request profileRequest =
                new BinaryContentDto.Request("photo.jpg", "image/jpeg", bytes, 3L);

        // when
        UserDto.Response result = userService.create(request, profileRequest);
        // 메모리에 남은 객체가 아니라 DB에 저장된 값을 다시 읽도록 비운다
        entityManager.flush();
        entityManager.clear();

        // then
        User user = userRepository.findById(result.getId()).orElseThrow();
        assertTrue(userStatusRepository.findByUserId(user.getId()).isPresent());

        BinaryContent profile = user.getProfile();
        assertNotNull(profile);
        assertEquals("photo.jpg", profile.getFileName());
        assertEquals("image/jpeg", profile.getContentType());
        assertEquals(3L, profile.getSize());
        try (InputStream saved = storage.get(profile.getId())) {
            assertArrayEquals(bytes, saved.readAllBytes());
        }
    }
}
