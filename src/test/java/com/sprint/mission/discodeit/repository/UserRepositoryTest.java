package com.sprint.mission.discodeit.repository;

import static org.assertj.core.api.Assertions.*;
import com.sprint.mission.discodeit.entity.*;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

@org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase(replace = org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE)
@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing
class UserRepositoryTest {
    @Autowired UserRepository repository;

    private User save(String name) {
        User user = new User(name, name + "@test.com", "password", null);
        new UserStatus(user, Instant.now());
        return repository.saveAndFlush(user);
    }

    @Test void findByUsernameReturnsMatchingUser() {
        User user = save("tester");
        assertThat(repository.findByUsername("tester")).contains(user);
        assertThat(repository.existsByUsername("tester")).isTrue();
        assertThat(repository.existsByEmail("tester@test.com")).isTrue();
        assertThat(user.getCreatedAt()).isNotNull();
    }

    @Test void unknownUsernameAndEmailDoNotMatch() {
        save("tester");
        assertThat(repository.findByUsername("missing")).isEmpty();
        assertThat(repository.existsByUsername("missing")).isFalse();
        assertThat(repository.existsByEmail("missing@test.com")).isFalse();
    }

    @Test void fetchQueryIncludesStatusAndOptionalProfile() {
        User user = save("tester");
        assertThat(repository.findAllWithProfileAndStatus()).containsExactly(user);
        assertThat(user.getStatus().getLastActiveAt()).isNotNull();
        assertThat(user.getProfile()).isNull();
    }

    @Test void fetchQueryReturnsEmptyWhenNoUsersExist() {
        assertThat(repository.findAllWithProfileAndStatus()).isEmpty();
    }

    @Test void pagingSortsAndLimitsUsers() {
        User beta = save("beta");
        save("alpha");
        Page<User> page = repository.findAll(PageRequest.of(0, 1, Sort.by("username").descending()));
        assertThat(page.getContent()).containsExactly(beta);
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.hasNext()).isTrue();
    }

    @Test void pageBeyondLastReturnsNoUsers() {
        save("tester");
        assertThat(repository.findAll(PageRequest.of(2, 1, Sort.by("username")))).isEmpty();
    }
}
