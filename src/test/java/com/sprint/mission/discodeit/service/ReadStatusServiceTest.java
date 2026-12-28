package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusFindAllRequest;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.readstatus.DuplicateReadStatusException;
import com.sprint.mission.discodeit.exception.readstatus.ReadStatusNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.fixture.ChannelFixture;
import com.sprint.mission.discodeit.fixture.ReadStatusFixture;
import com.sprint.mission.discodeit.fixture.UserFixture;
import com.sprint.mission.discodeit.mapper.PageableMapper;
import com.sprint.mission.discodeit.mapper.PageableMapperImpl;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.mapper.ReadStatusMapperImpl;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.basic.BasicReadStatusService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
public class ReadStatusServiceTest {
    @Mock
    private ReadStatusRepository readStatusRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ChannelRepository channelRepository;

    @Spy
    private ReadStatusMapper readStatusMapper = new ReadStatusMapperImpl();

    @Spy
    private PageableMapper pageableMapper = new PageableMapperImpl();

    @InjectMocks
    private BasicReadStatusService readStatusService;

    // ===== 생성 =====

    @Test
    @DisplayName("읽음 상태가 정상적으로 생성된다")
    void create_success() {
        // given
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        ReadStatusCreateRequest request = new ReadStatusCreateRequest(channelId, userId, Instant.now());
        User user = UserFixture.defaultUser();
        Channel channel = ChannelFixture.defaultChannel();
        ReadStatus readStatus = ReadStatusFixture.builder().id(UUID.randomUUID()).build();
        ArgumentCaptor<ReadStatus> captor = ArgumentCaptor.forClass(ReadStatus.class);

        given(userRepository.findById(userId)).willReturn(Optional.of(user));
        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
        given(readStatusRepository.findByChannelIdAndUserId(channelId, userId))
                .willReturn(Optional.empty());
        given(readStatusRepository.save(any(ReadStatus.class))).willReturn(readStatus);

        // when
        ReadStatusDto result = readStatusService.create(request);

        // then
        then(readStatusRepository).should().save(captor.capture());
        assertThat(captor.getValue().getUser()).isSameAs(user);
        assertThat(captor.getValue().getChannel()).isSameAs(channel);
        assertThat(result.id()).isEqualTo(readStatus.getId());
    }

    @Test
    @DisplayName("이미 읽음 상태가 존재하면 생성에 실패한다")
    void create_fail_duplicate() {
        // given
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        ReadStatusCreateRequest request = new ReadStatusCreateRequest(channelId, userId, Instant.now());

        given(userRepository.findById(userId))
                .willReturn(Optional.of(UserFixture.defaultUser()));
        given(channelRepository.findById(channelId))
                .willReturn(Optional.of(ChannelFixture.defaultChannel()));
        given(readStatusRepository.findByChannelIdAndUserId(channelId, userId))
                .willReturn(Optional.of(ReadStatusFixture.defaultReadStatus()));

        // when & then
        assertThatThrownBy(() -> readStatusService.create(request))
                .isInstanceOf(DuplicateReadStatusException.class);

        then(readStatusRepository).should(never()).save(any(ReadStatus.class));
    }

    @Test
    @DisplayName("존재하지 않는 사용자이면 생성에 실패한다")
    void create_fail_userNotFound() {
        // given
        UUID userId = UUID.randomUUID();
        ReadStatusCreateRequest request =
                new ReadStatusCreateRequest(UUID.randomUUID(), userId, Instant.now());

        given(userRepository.findById(userId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> readStatusService.create(request))
                .isInstanceOf(UserNotFoundException.class);

        then(readStatusRepository).should(never()).save(any(ReadStatus.class));
    }

    @Test
    @DisplayName("존재하지 않는 채널이면 생성에 실패한다")
    void create_fail_channelNotFound() {
        // given
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        ReadStatusCreateRequest request = new ReadStatusCreateRequest(channelId, userId, Instant.now());

        given(userRepository.findById(userId))
                .willReturn(Optional.of(UserFixture.defaultUser()));
        given(channelRepository.findById(channelId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> readStatusService.create(request))
                .isInstanceOf(ChannelNotFoundException.class);

        then(readStatusRepository).should(never()).save(any(ReadStatus.class));
    }

    // ===== 목록 조회 =====

    @Test
    @DisplayName("사용자의 읽음 상태 목록이 정상적으로 조회된다")
    void findAllByUserId_success() {
        // given
        UUID userId = UUID.randomUUID();
        ReadStatusFindAllRequest request = new ReadStatusFindAllRequest(userId, null);
        Pageable pageable = PageRequest.of(0, 10);
        ReadStatus readStatus = ReadStatusFixture.builder().id(UUID.randomUUID()).build();

        given(readStatusRepository.findAllByUserIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                eq(userId), any(Instant.class), eq(pageable)))
                .willReturn(new SliceImpl<>(List.of(readStatus), pageable, false));

        // when
        PageResponse<ReadStatusDto> response = readStatusService.findAllByUserId(request, pageable);

        // then
        assertThat(response.content())
                .extracting(ReadStatusDto::id)
                .containsExactly(readStatus.getId());
        assertThat(response.hasNext()).isFalse();
    }

    @Test
    @DisplayName("조회할 읽음 상태가 없으면 빈 목록을 반환한다")
    void findAllByUserId_fail_emptyList() {
        // given
        UUID userId = UUID.randomUUID();
        Instant cursor = Instant.now();
        ReadStatusFindAllRequest request = new ReadStatusFindAllRequest(userId, cursor);
        Pageable pageable = PageRequest.of(0, 10);

        given(readStatusRepository.findAllByUserIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                userId, cursor, pageable))
                .willReturn(new SliceImpl<>(List.of(), pageable, false));

        // when
        PageResponse<ReadStatusDto> response = readStatusService.findAllByUserId(request, pageable);

        // then
        assertThat(response.content()).isEmpty();
        assertThat(response.hasNext()).isFalse();
        assertThat(response.nextCursor()).isNull();
    }

    // ===== 수정 =====

    @Test
    @DisplayName("마지막 읽음 시간이 정상적으로 수정된다")
    void update_success() {
        // given
        UUID id = UUID.randomUUID();
        ReadStatus readStatus = ReadStatusFixture.builder().id(UUID.randomUUID()).build();
        Instant newLastReadAt = Instant.now().plusSeconds(60);
        ReadStatusUpdateRequest request = new ReadStatusUpdateRequest(newLastReadAt);

        given(readStatusRepository.findById(id)).willReturn(Optional.of(readStatus));

        // when
        ReadStatusDto result = readStatusService.update(id, request);

        // then
        assertThat(readStatus.getLastReadAt()).isEqualTo(newLastReadAt);
        assertThat(result.lastReadAt()).isEqualTo(newLastReadAt);
    }

    @Test
    @DisplayName("존재하지 않는 읽음 상태는 수정할 수 없다")
    void update_fail_notFound() {
        // given
        UUID id = UUID.randomUUID();
        ReadStatusUpdateRequest request = new ReadStatusUpdateRequest(Instant.now());

        given(readStatusRepository.findById(id)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> readStatusService.update(id, request))
                .isInstanceOf(ReadStatusNotFoundException.class);
    }

    // ===== 삭제 =====

    @Test
    @DisplayName("읽음 상태가 정상적으로 삭제된다")
    void delete_success() {
        // given
        UUID id = UUID.randomUUID();
        ReadStatus readStatus = ReadStatusFixture.builder().id(UUID.randomUUID()).build();

        given(readStatusRepository.findById(id)).willReturn(Optional.of(readStatus));

        // when
        readStatusService.delete(id);

        // then
        then(readStatusRepository).should().delete(readStatus);
    }

    @Test
    @DisplayName("존재하지 않는 읽음 상태는 삭제할 수 없다")
    void delete_fail_notFound() {
        // given
        UUID id = UUID.randomUUID();

        given(readStatusRepository.findById(id)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> readStatusService.delete(id))
                .isInstanceOf(ReadStatusNotFoundException.class);

        then(readStatusRepository).should(never()).delete(any(ReadStatus.class));
    }
}
