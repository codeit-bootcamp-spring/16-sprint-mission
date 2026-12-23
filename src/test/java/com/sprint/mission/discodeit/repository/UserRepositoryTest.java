package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import jakarta.persistence.EntityManager;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 실제 UserRepository가 H2에서 실행하는 조회 조건과 연관관계 매핑을 검증합니다.
 * 각 테스트는 독립적인 트랜잭션에서 실행되고 종료 시 롤백됩니다.
 */
@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@EnableJpaAuditing
// 자동 교체를 끄면 application-test.yaml에 지정한 PostgreSQL 호환 옵션이 유지된다.
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("사용자 레포지토리 슬라이스 테스트")
class UserRepositoryTest {

    @Autowired
    private UserRepository users;

    @Autowired
    private EntityManager entityManager;

    // 엔티티 리스너에 필요한 파일 저장소만 대체하고 Repository는 실제 구현체를 사용한다.
    @MockitoBean
    private BinaryContentStorage storage;

    /**
     * 사용자를 다시 조회했을 때 JPA Auditing이 기록한 생성 시각도 남아 있는지 확인합니다.
     */
    @Test
    @DisplayName("이름으로 사용자를 조회하면 저장한 ID와 생성 시각을 읽을 수 있다")
    void findByUsername_returnsPersistedUser() {
        // Given - 저장 직후의 객체를 재사용하지 않도록 1차 캐시를 비운다.
        User saved = saveUser("mina");
        entityManager.flush();
        entityManager.clear();

        // When - 이름으로 DB에서 다시 조회한다.
        User found = users.findByUsername("mina").orElseThrow();

        // Then - 동일한 사용자이고 생성 시각이 자동으로 기록됐는지 확인한다.
        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getCreatedAt()).isNotNull();
    }

    /**
     * 다른 사용자가 있어도 요청한 이름과 일치하지 않으면 결과가 없어야 합니다.
     */
    @Test
    @DisplayName("등록되지 않은 이름을 조회하면 빈 Optional을 반환한다")
    void findByUsername_returnsEmptyForUnknownName() {
        // Given - 검색할 이름과 다른 사용자를 저장한다.
        saveUser("mina");

        // When - 존재하지 않는 이름을 검색한다.
        Optional<User> result = users.findByUsername("min");

        // Then - 부분 일치하는 사용자를 반환하지 않는다.
        assertThat(result).isEmpty();
    }

    /**
     * 가입 시 사용하는 이름 중복 검사를 확인합니다.
     */
    @Test
    @DisplayName("이미 등록된 이름이면 true를 반환한다")
    void existsByUsername_returnsTrueForRegisteredName() {
        // Given - 이름을 등록한다.
        saveUser("mina");

        // When - 동일한 이름을 검사한다.
        boolean exists = users.existsByUsername("mina");

        // Then - 중복된 이름이다.
        assertThat(exists).isTrue();
    }

    /**
     * 이름이 비슷해도 정확히 일치하지 않으면 사용할 수 있습니다.
     */
    @Test
    @DisplayName("등록되지 않은 이름이면 false를 반환한다")
    void existsByUsername_returnsFalseForNewName() {
        // Given - 다른 이름을 등록한다.
        saveUser("mina");

        // When - 신규 이름을 검사한다.
        boolean exists = users.existsByUsername("min");

        // Then - 중복되지 않는다.
        assertThat(exists).isFalse();
    }

    /**
     * 사용자 이름과 별도로 이메일의 존재 여부를 검사합니다.
     */
    @Test
    @DisplayName("이미 등록된 이메일이면 true를 반환한다")
    void existsByEmail_returnsTrueForRegisteredEmail() {
        // Given - 이메일을 가진 사용자를 저장한다.
        User user = saveUser("mina");

        // When - 저장한 이메일을 검사한다.
        boolean exists = users.existsByEmail(user.getEmail());

        // Then - 해당 이메일은 이미 사용 중이다.
        assertThat(exists).isTrue();
    }

    /**
     * 이메일 주소의 도메인까지 일치해야 중복입니다.
     */
    @Test
    @DisplayName("도메인이 다른 이메일이면 false를 반환한다")
    void existsByEmail_returnsFalseForNewEmail() {
        // Given - mina@example.org를 등록한다.
        saveUser("mina");

        // When - 도메인이 다른 이메일을 검사한다.
        boolean exists = users.existsByEmail("mina@example.com");

        // Then - 서로 다른 주소로 판별한다.
        assertThat(exists).isFalse();
    }

    /**
     * 수정 대상 이외의 사용자가 같은 이름을 쓰는지 검사합니다.
     */
    @Test
    @DisplayName("다른 사용자가 쓰는 이름은 중복으로 판정한다")
    void existsByUsernameAndIdNot_detectsAnotherUser() {
        // Given - 수정 대상과 이름을 이미 사용 중인 계정을 준비한다.
        User target = saveUser("mina");
        saveUser("june");

        // When - 수정 대상 ID만 검사에서 제외한다.
        boolean duplicate = users.existsByUsernameAndIdNot("june", target.getId());

        // Then - 다른 사용자는 검사 대상에 남는다.
        assertThat(duplicate).isTrue();
    }

    /**
     * 이름을 변경하지 않는 수정 요청에서 본인과 충돌하지 않아야 합니다.
     */
    @Test
    @DisplayName("본인이 쓰는 이름은 중복에서 제외한다")
    void existsByUsernameAndIdNot_excludesCurrentUser() {
        // Given - 수정 대상을 저장한다.
        User target = saveUser("mina");

        // When - 본인의 이름과 ID로 검사한다.
        boolean duplicate = users.existsByUsernameAndIdNot(target.getUsername(), target.getId());

        // Then - 본인의 이름을 유지할 수 있다.
        assertThat(duplicate).isFalse();
    }

    /**
     * 본인 제외 조건이 다른 사용자의 이메일까지 제외하지 않는지 확인합니다.
     */
    @Test
    @DisplayName("다른 사용자의 이메일은 중복으로 판정한다")
    void existsByEmailAndIdNot_detectsAnotherUser() {
        // Given - 이메일이 다른 두 계정을 저장한다.
        User target = saveUser("mina");
        User other = saveUser("june");

        // When - 다른 계정의 이메일과 수정 대상의 ID로 검사한다.
        boolean duplicate = users.existsByEmailAndIdNot(other.getEmail(), target.getId());

        // Then - 이미 사용 중인 주소다.
        assertThat(duplicate).isTrue();
    }

    /**
     * 다른 필드만 수정할 때 기존 이메일을 계속 사용할 수 있어야 합니다.
     */
    @Test
    @DisplayName("본인의 이메일은 중복에서 제외한다")
    void existsByEmailAndIdNot_excludesCurrentUser() {
        // Given - 수정 대상을 저장한다.
        User target = saveUser("mina");

        // When - 본인 이메일과 ID를 전달한다.
        boolean duplicate = users.existsByEmailAndIdNot(target.getEmail(), target.getId());

        // Then - 자신과의 중복은 무시한다.
        assertThat(duplicate).isFalse();
    }

    /**
     * LEFT JOIN FETCH가 프로필이 없는 사용자도 포함하고 연관 객체를 초기화하는지 확인합니다.
     */
    @Test
    @DisplayName("프로필 유무와 관계없이 사용자와 상태를 함께 조회한다")
    void findAllWithProfileAndStatus_loadsAssociations() {
        // Given - 프로필은 별도 저장하고 사용자 상태는 영속성 전이로 저장한다.
        BinaryContent profile = new BinaryContent("profile.png", "image/png", 10L);
        entityManager.persist(profile);
        users.save(new User("mina", "mina@example.org", "hash", profile));
        saveUser("june");
        entityManager.flush();
        entityManager.clear();

        // When - 저장할 때 사용한 객체가 없는 상태에서 Fetch Join 쿼리를 실행한다.
        List<User> result = users.findAllWithProfileAndStatus();

        // Then - 연관 객체의 속성에 접근하기 전에 로딩 상태부터 확인한다.
        assertThat(result).extracting(User::getUsername).containsExactlyInAnyOrder("mina", "june");
        for (User user : result) {
            assertThat(user.getStatus()).isNotNull();
            assertThat(Hibernate.isInitialized(user.getStatus())).isTrue();
            if ("mina".equals(user.getUsername())) {
                assertThat(user.getProfile()).isNotNull();
                assertThat(Hibernate.isInitialized(user.getProfile())).isTrue();
                assertThat(user.getProfile().getId()).isEqualTo(profile.getId());
            } else {
                assertThat(user.getProfile()).isNull();
            }
        }
    }

    /**
     * 조회 대상이 없을 때 호출자가 별도 null 검사를 하지 않아도 됩니다.
     */
    @Test
    @DisplayName("등록된 사용자가 없으면 빈 목록을 반환한다")
    void findAllWithProfileAndStatus_returnsEmptyList() {
        // Given - 사용자를 저장하지 않은 상태에서 시작한다.
        // When - 전체 사용자 목록을 요청한다.
        List<User> result = users.findAllWithProfileAndStatus();

        // Then - 빈 목록을 반환한다.
        assertThat(result).isEmpty();
    }

    /**
     * 입력 순서와 정렬 순서가 다를 때 두 번째 페이지에 올 사용자와 전체 건수를 검증합니다.
     */
    @Test
    @DisplayName("이름 오름차순으로 정렬한 뒤 두 번째 페이지를 조회한다")
    void findAll_returnsSortedSecondPage() {
        // Given - 이름 오름차순과 다른 순서로 저장한다.
        saveUser("zoe");
        saveUser("anna");
        saveUser("mina");
        PageRequest request = PageRequest.of(1, 2, Sort.by("username").ascending());

        // When - 페이지 번호는 0부터 시작하므로 1은 두 번째 페이지다.
        Page<User> page = users.findAll(request);

        // Then - anna, mina 다음의 zoe만 남는다.
        assertThat(page.getContent()).extracting(User::getUsername).containsExactly("zoe");
        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.hasNext()).isFalse();
    }

    /**
     * 마지막 페이지를 벗어나도 전체 사용자 수는 유지됩니다.
     */
    @Test
    @DisplayName("조회 범위를 벗어난 페이지는 내용이 비어 있다")
    void findAll_returnsEmptyPagePastEnd() {
        // Given - 한 건만 저장하고 두 번째 페이지를 요청한다.
        saveUser("mina");
        PageRequest request = PageRequest.of(1, 1, Sort.by("username").descending());

        // When - 마지막 페이지 다음을 조회한다.
        Page<User> page = users.findAll(request);

        // Then - 현재 페이지 건수와 전체 건수를 구분한다.
        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    /**
     * 이메일이 달라도 사용자 이름이 같으면 DB의 UNIQUE 제약이 저장을 거부하는지 확인합니다.
     */
    @Test
    @DisplayName("사용자 이름이 중복되면 이메일이 달라도 저장할 수 없다")
    void saveAndFlush_rejectsDuplicateUsername() {
        // Given - 첫 사용자를 DB에 반영하고 이름만 같은 두 번째 사용자를 준비한다.
        User existing = saveUser("mina");
        users.flush();
        User duplicate = new User(existing.getUsername(), "june@example.org", "hash", null);

        // When - 두 번째 INSERT가 테스트 종료까지 지연되지 않도록 즉시 flush한다.
        assertThatThrownBy(() -> users.saveAndFlush(duplicate))
                // Then - 이름 중복으로 발생한 제약 위반이 Spring의 데이터 무결성 예외로 전달된다.
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    /**
     * 사용자 이름이 달라도 이메일이 같으면 DB의 UNIQUE 제약이 저장을 거부하는지 확인합니다.
     */
    @Test
    @DisplayName("이메일이 중복되면 사용자 이름이 달라도 저장할 수 없다")
    void saveAndFlush_rejectsDuplicateEmail() {
        // Given - 첫 사용자를 DB에 반영하고 이메일만 같은 두 번째 사용자를 준비한다.
        User existing = saveUser("mina");
        users.flush();
        User duplicate = new User("june", existing.getEmail(), "hash", null);

        // When - 두 번째 사용자의 INSERT를 실행해 이메일 중복 제약을 검사한다.
        assertThatThrownBy(() -> users.saveAndFlush(duplicate))
                // Then - 이메일 중복으로 발생한 제약 위반이 Spring의 데이터 무결성 예외로 전달된다.
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("이름과 이메일이 다르면 저장할 수 있다")
    void saveAndFlush_savesDistinctUser() {
        // Given
        saveUser("mina");
        users.flush();

        // When
        User saved = users.saveAndFlush(
                new User("june", "june@example.org", "hash", null));

        // Then
        assertThat(saved.getId()).isNotNull();
        assertThat(users.count()).isEqualTo(2);
    }

    /**
     * 테스트마다 고유한 이름에 대응하는 이메일을 만들어 사용자를 저장합니다.
     */
    private User saveUser(String username) {
        return users.save(new User(username, username + "@example.org", "hash", null));
    }
}
