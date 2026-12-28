package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.fixture.UserFixture;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@EnableJpaAuditing
public class UserRepositoryTest {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserStatusRepository userStatusRepository;

    @Test
    @DisplayName("커서 이전에 생성된 사용자를 생성일 내림차순으로 조회한다")
    void findAllByCreatedAtLessThanOrderByCreatedAtDesc_success() throws InterruptedException {
        // given
        saveUser("user1");
        Thread.sleep(20);
        saveUser("user2");
        Thread.sleep(20);
        saveUser("user3");
        userRepository.flush();
        Instant cursor = Instant.now().plusSeconds(10);

        // when
        Slice<User> result = userRepository
                .findAllByCreatedAtLessThanOrderByCreatedAtDesc(cursor, PageRequest.of(0, 2));

        // then
        assertThat(result.getContent()).extracting(User::getUsername)
                .containsExactly("user3", "user2");
        assertThat(result.hasNext()).isTrue();
    }

    @Test
    @DisplayName("커서 이전에 생성된 사용자가 없으면 빈 슬라이스를 반환한다")
    void findAllByCreatedAtLessThanOrderByCreatedAtDesc_fail_empty() {
        // given
        saveUser("user1");
        userRepository.flush();

        // when
        Slice<User> result = userRepository
                .findAllByCreatedAtLessThanOrderByCreatedAtDesc(Instant.MIN, PageRequest.of(0, 10));

        // then
        assertThat(result.getContent()).isEmpty();
        assertThat(result.hasNext()).isFalse();
    }

    private void saveUser(String username) {
        User user = userRepository.save(UserFixture.builder().username(username).email(username + "@test.com").build());
        if (user.getStatus() != null) {
            userStatusRepository.save(user.getStatus());
        }
    }
}
