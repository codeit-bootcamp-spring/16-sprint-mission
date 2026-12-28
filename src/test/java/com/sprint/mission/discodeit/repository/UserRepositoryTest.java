
package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing
class UserRepositoryTest {

  @Autowired
  private UserRepository repository;

  @Test
  void 사용자이름으로중복검사_성공() {
    repository.saveAndFlush(
        new User(
            "tester",
            "tester@example.com",
            "encoded-password"
        )
    );

    assertThat(
        repository.existsByUsernameIgnoreCase("TESTER")
    ).isTrue();
  }

  @Test
  void 사용자이름으로중복검사_실패_없는이름() {
    assertThat(
        repository.existsByUsernameIgnoreCase("unknown")
    ).isFalse();
  }

  @Test
  void 이메일중복검사_성공() {
    repository.saveAndFlush(
        new User(
            "tester",
            "tester@example.com",
            "encoded-password"
        )
    );

    assertThat(
        repository.existsByEmailIgnoreCase("TESTER@EXAMPLE.COM")
    ).isTrue();
  }

  @Test
  void 사용자이름오름차순조회_성공() {
    repository.save(
        new User("zoe", "zoe@example.com", "password")
    );
    repository.save(
        new User("adam", "adam@example.com", "password")
    );

    repository.flush();

    assertThat(repository.findAllByOrderByUsernameAsc())
        .extracting(User::getUsername)
        .containsExactly("adam", "zoe");
  }
}
