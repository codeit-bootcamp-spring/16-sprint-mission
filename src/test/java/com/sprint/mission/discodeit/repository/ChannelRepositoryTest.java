package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.type.ChannelType;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 실제 ChannelRepository가 H2에서 실행하는 조회 조건과 페이징·정렬을 검증합니다.
 * 각 테스트는 독립적인 트랜잭션에서 실행되고 종료 시 롤백됩니다.
 */
@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@EnableJpaAuditing
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("채널 레포지토리 슬라이스 테스트")
class ChannelRepositoryTest {

    @Autowired
    private ChannelRepository channels;

    @Autowired
    private EntityManager entityManager;

    // 엔티티 리스너에 필요한 파일 저장소만 대체한다.
    @MockitoBean
    private BinaryContentStorage storage;

    @Test
    @DisplayName("유형과 이름이 모두 일치하면 true를 반환한다")
    void existsByTypeAndName_returnsTrueForSameTypeAndName() {
        // Given
        savePublicChannel("general");

        // When
        boolean exists = channels.existsByTypeAndName(ChannelType.PUBLIC, "general");

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("이름이 같아도 유형이 다르면 false를 반환한다")
    void existsByTypeAndName_returnsFalseForDifferentType() {
        // Given
        savePublicChannel("general");

        // When
        boolean exists = channels.existsByTypeAndName(ChannelType.PRIVATE, "general");

        // Then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("다른 채널이 쓰는 이름은 중복으로 판정한다")
    void existsByTypeAndNameAndIdNot_detectsAnotherChannel() {
        // Given
        Channel target = savePublicChannel("general");
        savePublicChannel("notice");

        // When
        boolean duplicate = channels.existsByTypeAndNameAndIdNot(
                ChannelType.PUBLIC, "notice", target.getId());

        // Then
        assertThat(duplicate).isTrue();
    }

    @Test
    @DisplayName("본인이 쓰는 이름은 중복에서 제외한다")
    void existsByTypeAndNameAndIdNot_excludesCurrentChannel() {
        // Given
        Channel target = savePublicChannel("general");

        // When
        boolean duplicate = channels.existsByTypeAndNameAndIdNot(
                ChannelType.PUBLIC, "general", target.getId());

        // Then
        assertThat(duplicate).isFalse();
    }

    @Test
    @DisplayName("지정한 유형의 채널만 조회한다")
    void findAllByType_returnsOnlyMatchingType() {
        // Given
        Channel general = savePublicChannel("general");
        channels.save(Channel.createPrivateChannel());
        entityManager.flush();
        entityManager.clear();

        // When
        List<Channel> result = channels.findAllByType(ChannelType.PUBLIC);

        // Then
        assertThat(result).extracting(Channel::getId).containsExactly(general.getId());
    }

    @Test
    @DisplayName("해당 유형의 채널이 없으면 빈 목록을 반환한다")
    void findAllByType_returnsEmptyWhenNoMatchingType() {
        // Given
        savePublicChannel("general");

        // When
        List<Channel> result = channels.findAllByType(ChannelType.PRIVATE);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("이름 오름차순으로 정렬한 뒤 두 번째 페이지를 조회한다")
    void findAll_returnsSortedSecondPage() {
        // Given - 정렬 순서와 다른 순서로 저장한다.
        savePublicChannel("zeta");
        savePublicChannel("alpha");
        savePublicChannel("middle");
        PageRequest request = PageRequest.of(1, 2, Sort.by("name").ascending());

        // When
        Page<Channel> page = channels.findAll(request);

        // Then
        assertThat(page.getContent()).extracting(Channel::getName).containsExactly("zeta");
        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.hasNext()).isFalse();
    }

    @Test
    @DisplayName("조회 범위를 벗어난 페이지는 내용이 비어 있다")
    void findAll_returnsEmptyPagePastEnd() {
        // Given
        savePublicChannel("general");
        PageRequest request = PageRequest.of(1, 1, Sort.by("name").ascending());

        // When
        Page<Channel> page = channels.findAll(request);

        // Then
        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    private Channel savePublicChannel(String name) {
        return channels.save(new Channel(name, "설명"));
    }
}