package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.request.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.type.ChannelType;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.DuplicateChannelException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.exception.user.ReferencedUserNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.*;

/**
 * 공개 채널과 비공개 채널의 생성, 수정, 삭제 및 조회 규칙을 검증합니다.
 * 저장소의 조회 결과는 직접 지정하고 채널 변환에는 실제 MapStruct 구현체를 사용합니다.
 */
@DisplayName("채널 서비스 단위 테스트")
@ExtendWith(MockitoExtension.class)
class BasicChannelServiceTest {

    @Mock ChannelRepository channels;
    @Mock UserRepository users;
    @Mock MessageRepository messages;
    @Mock ReadStatusRepository statuses;
    @Mock UserMapper userMapper;
    // @Spy는 별도 설정이 없으면 MapStruct가 생성한 실제 변환 메서드를 실행한다.
    @Spy ChannelMapper channelMapper = Mappers.getMapper(ChannelMapper.class);
    @InjectMocks BasicChannelService service;

    private final UUID channelId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final User user = new User("mina", "mina@example.org", "hash", null);
    private final UserDto participant = new UserDto(userId, "mina", "mina@example.org", null, true);

    /**
     * 저장소에 전달한 채널을 그대로 반환하도록 설정해 공개 유형과 입력값이 유지되고 참여자 목록은 비어 있는지 확인합니다.
     */
    @Test
    @DisplayName("공개 채널을 생성하면 이름과 설명이 응답에 담긴다")
    void createPublicChannel_savesNameAndDescription() {
        // Given — save가 전달받은 채널을 그대로 반환하도록 해 서비스가 생성한 엔티티를 실제 Mapper로 변환한다.
        PublicChannelCreateRequest request = new PublicChannelCreateRequest("general", "공지");
        given(channels.save(any(Channel.class))).willAnswer(call -> call.getArgument(0));

        // When — 이름과 설명을 지정해 공개 채널을 생성한다.
        ChannelDto result = service.createPublicChannel(request);

        // Then — 응답의 유형과 입력값, 빈 참여자 목록을 확인하고 채널 저장이 한 번 호출됐는지 검증한다.
        assertThat(result.type()).isEqualTo(ChannelType.PUBLIC);
        assertThat(result.name()).isEqualTo("general");
        assertThat(result.description()).isEqualTo("공지");
        assertThat(result.participants()).isEmpty();
        then(channels).should().save(any(Channel.class));
    }

    /**
     * 같은 이름의 공개 채널이 이미 있을 때 중복 예외가 발생하고 저장 메서드가 호출되지 않는지 확인합니다.
     */
    @Test
    @DisplayName("이름이 중복되면 공개 채널을 저장하지 않는다")
    void createPublicChannel_rejectsDuplicateName() {
        // Given — PUBLIC 유형에 같은 이름의 채널이 이미 존재한다고 설정한다.
        PublicChannelCreateRequest request = new PublicChannelCreateRequest("general", "공지");
        given(channels.existsByTypeAndName(ChannelType.PUBLIC, "general")).willReturn(true);

        // When — 중복된 이름으로 공개 채널 생성을 요청한다.
        assertThatThrownBy(() -> service.createPublicChannel(request))
                // Then — 중복 예외가 발생하고 새 채널은 저장되지 않아야 한다.
                .isInstanceOf(DuplicateChannelException.class);
        then(channels).should(never()).save(any());
    }

    /**
     * 중복된 ID로 사용자를 한 번만 조회하고 해당 사용자를 비공개 채널의 참여자 목록에 한 번만 포함하는지 확인합니다.
     */
    @Test
    @DisplayName("같은 참여자를 두 번 지정해도 읽음 상태는 한 건만 저장한다")
    void createPrivateChannel_savesOneReadStatusPerDistinctParticipant() {
        // Given — 한 참여자 ID를 두 번 넣어 중복 제거가 필요한 상황을 만든다.
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of(userId, userId));
        given(users.findById(userId)).willReturn(Optional.of(user));
        given(channels.save(any(Channel.class))).willAnswer(call -> call.getArgument(0));
        given(userMapper.toDto(user)).willReturn(participant);

        // When — 중복 ID가 포함된 요청으로 비공개 채널을 생성한다.
        ChannelDto result = service.createPrivateChannel(request);

        // Then — 응답에는 한 명만 포함되고 해당 사용자의 조회와 읽음 상태 저장도 각각 한 번이어야 한다.
        assertThat(result.type()).isEqualTo(ChannelType.PRIVATE);
        assertThat(result.participants()).containsExactly(participant);
        then(users).should().findById(userId);
        // argThat으로 저장 인자를 검사해 읽음 상태가 해당 사용자와 비공개 채널에 연결됐는지 확인한다.
        then(statuses).should().save(argThat(status -> status.getUser() == user
                && status.getChannel().getType() == ChannelType.PRIVATE));
    }

    /**
     * 참여자를 찾지 못하면 채널과 읽음 상태를 저장하기 전에 처리가 중단되는지 확인합니다.
     */
    @Test
    @DisplayName("존재하지 않는 참여자가 있으면 비공개 채널 생성에 실패한다")
    void createPrivateChannel_rejectsMissingParticipant() {
        // Given — 참여자 ID에 해당하는 사용자를 찾을 수 없도록 설정한다.
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of(userId));
        given(users.findById(userId)).willReturn(Optional.empty());

        // When — 등록되지 않은 사용자를 포함해 채널 생성을 요청한다.
        assertThatThrownBy(() -> service.createPrivateChannel(request))
                // Then — 사용자 조회 예외가 발생하고 채널이나 읽음 상태가 일부만 저장되는 일이 없어야 한다.
                .isInstanceOf(UserNotFoundException.class);
        then(channels).should(never()).save(any());
        then(statuses).shouldHaveNoInteractions();
    }

    /**
     * 설명을 생략한 수정 요청에서 기존 설명과 저장소가 반환한 최근 메시지 시각이 응답에 담기는지 확인합니다.
     */
    @Test
    @DisplayName("공개 채널 이름만 바꾸면 설명과 최근 메시지 시각이 유지된다")
    void updateChannel_preservesDescriptionAndLastMessageTimeWhenRenamed() {
        // Given — JPA가 생성하는 ID를 직접 지정하고 해당 ID의 최근 메시지 시각을 고정한다.
        Channel channel = new Channel("old", "공지");
        ReflectionTestUtils.setField(channel, "id", channelId);
        Instant latest = Instant.parse("2026-01-01T00:00:00Z");
        given(channels.findById(channelId)).willReturn(Optional.of(channel));
        given(messages.findLastMessageAtByChannelId(channelId)).willReturn(latest);

        // When — 설명은 null로 두고 공개 채널의 이름만 수정한다.
        ChannelDto result = service.updateChannel(channelId, new PublicChannelUpdateRequest("new", null));

        // Then — 엔티티의 이름은 바뀌고 응답에는 기존 설명과 조회한 최근 메시지 시각이 담겨야 한다.
        assertThat(channel.getName()).isEqualTo("new");
        assertThat(result.description()).isEqualTo("공지");
        assertThat(result.lastMessageAt()).isEqualTo(latest);
    }

    /**
     * 수정 금지 예외가 발생한 뒤에도 이름은 비어 있어야 하며 최근 메시지 시각을 조회할 필요가 없습니다.
     */
    @Test
    @DisplayName("비공개 채널의 이름은 수정할 수 없다")
    void updateChannel_rejectsPrivateChannel() {
        // Given — 수정 대상은 이름이 없는 PRIVATE 채널이다.
        Channel channel = Channel.createPrivateChannel();
        given(channels.findById(channelId)).willReturn(Optional.of(channel));
        PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("new", null);

        // When — 비공개 채널에 새 이름을 지정한다.
        assertThatThrownBy(() -> service.updateChannel(channelId, request))
                // Then — 수정 금지 예외가 발생하고 이름 변경과 최근 메시지 조회가 모두 생략되어야 한다.
                .isInstanceOf(PrivateChannelUpdateException.class);
        assertThat(channel.getName()).isNull();
        then(messages).shouldHaveNoInteractions();
    }

    /**
     * 여러 저장소의 호출 순서를 추적해 연관 데이터 삭제와 {@code flush()}가 채널 삭제보다 앞서는지 확인합니다.
     */
    @Test
    @DisplayName("채널을 삭제하기 전에 메시지와 읽음 상태를 정리한다")
    void deleteChannel_deletesMessagesAndReadStatusesFirst() {
        // Given — 삭제할 채널이 존재해 연관 데이터 정리 단계까지 진행할 수 있다.
        Channel channel = new Channel("general", "공지");
        given(channels.findById(channelId)).willReturn(Optional.of(channel));

        // When — 채널 ID로 삭제를 요청한다.
        service.deleteChannel(channelId);

        // Then — 여러 Repository의 호출 순서를 함께 검사해 연관 데이터 삭제와 flush가 채널 삭제보다 앞서는지 확인한다.
        InOrder order = inOrder(messages, statuses, channels);
        then(messages).should(order).deleteByChannel_Id(channelId);
        then(statuses).should(order).deleteByChannel_Id(channelId);
        then(channels).should(order).flush();
        then(channels).should(order).delete(channel);
    }

    /**
     * 채널 조회가 실패한 경우 채널 삭제와 메시지 및 읽음 상태 저장소 호출이 모두 생략되는지 확인합니다.
     */
    @Test
    @DisplayName("삭제할 채널이 없으면 연관 데이터에 접근하지 않는다")
    void deleteChannel_skipsRelatedDeletesWhenChannelIsMissing() {
        // Given — 채널 조회 결과가 비어 있는 상황을 준비한다.
        given(channels.findById(channelId)).willReturn(Optional.empty());

        // When — 존재하지 않는 채널을 삭제한다.
        assertThatThrownBy(() -> service.deleteChannel(channelId))
                // Then — 채널 조회 실패 후 메시지와 읽음 상태 Repository까지 호출되지 않아야 한다.
                .isInstanceOf(ChannelNotFoundException.class);
        then(channels).should(never()).delete(any());
        then(messages).shouldHaveNoInteractions();
        then(statuses).shouldHaveNoInteractions();
    }

    /**
     * 공개 채널이 참여 목록에도 포함되는 상황을 재현합니다.
     * 결과의 순서와 개수, 각 채널에 연결된 참여자와 최근 메시지 시각을 확인합니다.
     */
    @Test
    @DisplayName("공개 채널과 참여 중인 비공개 채널을 중복 없이 조회한다")
    void findAllByUserId_returnsPublicAndJoinedPrivateChannelsWithoutDuplicates() {
        // Given — 사용자가 공개 채널과 비공개 채널 모두에 참여해 공개 채널이 두 조회 결과에 겹치도록 한다.
        // DB 없이 채널별 집계 결과와 참여자를 구분할 수 있도록 ID를 지정한다.
        Channel publicChannel = new Channel("general", "공지");
        Channel privateChannel = Channel.createPrivateChannel();
        UUID privateId = UUID.randomUUID();
        ReflectionTestUtils.setField(publicChannel, "id", channelId);
        ReflectionTestUtils.setField(privateChannel, "id", privateId);
        Instant latest = Instant.parse("2026-01-01T00:00:00Z");
        ReadStatus membership = new ReadStatus(user, privateChannel, latest);
        given(users.existsById(userId)).willReturn(true);
        given(channels.findAllByType(ChannelType.PUBLIC)).willReturn(List.of(publicChannel));
        given(statuses.findAllByUserIdWithChannel(userId))
                .willReturn(List.of(new ReadStatus(user, publicChannel, latest), membership));
        // 최근 메시지는 비공개 채널에만 있다. 두 채널의 집계 결과가 뒤바뀌면 검증이 실패한다.
        given(messages.findLastMessageAtByChannelIds(List.of(channelId, privateId)))
                .willReturn(List.<Object[]>of(new Object[]{privateId, latest}));
        given(statuses.findAllByChannelIdsWithUser(List.of(privateId))).willReturn(List.of(membership));
        given(userMapper.toDto(user)).willReturn(participant);

        // When — 사용자가 볼 수 있는 채널 목록을 조회한다.
        List<ChannelDto> result = service.findAllByUserId(userId);

        // Then — extracting으로 ID만 추출하고 containsExactly로 순서와 개수까지 확인한다.
        assertThat(result).extracting(ChannelDto::id).containsExactly(channelId, privateId);
        // 공개 채널과 비공개 채널에 각각 올바른 최근 시각과 참여자 목록이 연결돼야 한다.
        assertThat(result.get(0).lastMessageAt()).isNull();
        assertThat(result.get(0).participants()).isEmpty();
        assertThat(result.get(1).lastMessageAt()).isEqualTo(latest);
        assertThat(result.get(1).participants()).containsExactly(participant);
    }

    /**
     * 사용자 존재 여부 검사에서 실패하면 채널과 참여 정보를 조회하기 전에 예외가 발생하는지 확인합니다.
     */
    @Test
    @DisplayName("사용자가 없으면 채널 목록을 조회하지 않는다")
    void findAllByUserId_skipsChannelLookupWhenUserIsMissing() {
        // Given — 사용자 존재 여부 검사에서 false를 반환한다.
        given(users.existsById(userId)).willReturn(false);

        // When — 등록되지 않은 사용자의 채널 목록을 요청한다.
        assertThatThrownBy(() -> service.findAllByUserId(userId))
                // Then — 참조 사용자 예외가 발생하고 채널과 참여 정보 조회를 시작하지 않아야 한다.
                .isInstanceOf(ReferencedUserNotFoundException.class);
        then(channels).shouldHaveNoInteractions();
        then(statuses).shouldHaveNoInteractions();
    }
}
