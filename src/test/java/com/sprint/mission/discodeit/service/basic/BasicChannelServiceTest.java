package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BasicChannelServiceTest {

    @Mock
    private ChannelRepository channelRepository;
    @Mock
    private ReadStatusRepository readStatusRepository;
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ChannelMapper channelMapper;

    @InjectMocks
    private BasicChannelService channelService;

    @Captor
    private ArgumentCaptor<List<ReadStatus>> readStatusesCaptor;

    private final UUID channelId = UUID.randomUUID();

    @Test
    @DisplayName("PUBLIC 채널 create 성공: 공개 채널을 저장한다")
    void createPublic_success() {
        // given
        PublicChannelCreateRequest request = new PublicChannelCreateRequest("공지", "공지 채널");
        ChannelDto expected = channelDto(ChannelType.PUBLIC, "공지", "공지 채널");
        given(channelMapper.toDto(any(Channel.class))).willReturn(expected);

        // when
        ChannelDto result = channelService.create(request);

        // then
        assertThat(result).isEqualTo(expected);
        ArgumentCaptor<Channel> captor = ArgumentCaptor.forClass(Channel.class);
        then(channelRepository).should().save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(ChannelType.PUBLIC);
        assertThat(captor.getValue().getName()).isEqualTo("공지");
        then(readStatusRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("PUBLIC 채널 create 실패: 저장에 실패하면 예외가 전파된다")
    void createPublic_saveFails_fail() {
        // given
        PublicChannelCreateRequest request = new PublicChannelCreateRequest("공지", "공지 채널");
        willThrow(new DataIntegrityViolationException("저장 실패"))
                .given(channelRepository).save(any(Channel.class));

        // when & then
        assertThatThrownBy(() -> channelService.create(request))
                .isInstanceOf(DataIntegrityViolationException.class);
        then(channelMapper).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("PRIVATE 채널 create 성공: 참여자별 읽음 상태를 함께 저장한다")
    void createPrivate_success() {
        // given
        User woody = new User("woody", "woody@test.com", "password", null);
        User buzz = new User("buzz", "buzz@test.com", "password", null);
        List<UUID> participantIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        ChannelDto expected = channelDto(ChannelType.PRIVATE, null, null);
        given(userRepository.findAllById(participantIds)).willReturn(List.of(woody, buzz));
        given(channelMapper.toDto(any(Channel.class))).willReturn(expected);

        // when
        ChannelDto result = channelService.create(new PrivateChannelCreateRequest(participantIds));

        // then
        assertThat(result).isEqualTo(expected);
        then(readStatusRepository).should().saveAll(readStatusesCaptor.capture());
        assertThat(readStatusesCaptor.getValue())
                .extracting(ReadStatus::getUser)
                .containsExactly(woody, buzz);
    }

    @Test
    @DisplayName("PRIVATE 채널 create 실패: 존재하지 않는 참여자가 있으면 채널을 만들지 않는다")
    void createPrivate_participantNotFound_fail() {
        // given
        UUID existingId = UUID.randomUUID();
        UUID missingId = UUID.randomUUID();
        List<UUID> participantIds = List.of(existingId, missingId);
        User woody = new User("woody", "woody@test.com", "password", null);
        ReflectionTestUtils.setField(woody, "id", existingId);
        given(userRepository.findAllById(participantIds)).willReturn(List.of(woody));

        // when & then
        assertThatThrownBy(
                () -> channelService.create(new PrivateChannelCreateRequest(participantIds)))
                .isInstanceOf(UserNotFoundException.class)
                .hasFieldOrPropertyWithValue("details", Map.of("userIds", List.of(missingId)));
        then(channelRepository).should(never()).save(any());
        then(readStatusRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("PRIVATE 채널 create 실패: 읽음 상태 저장에 실패하면 예외가 전파된다")
    void createPrivate_saveReadStatusFails_fail() {
        // given
        List<UUID> participantIds = List.of(UUID.randomUUID());
        given(userRepository.findAllById(participantIds))
                .willReturn(List.of(new User("woody", "woody@test.com", "password", null)));
        willThrow(new DataIntegrityViolationException("저장 실패"))
                .given(readStatusRepository).saveAll(any());

        // when & then
        assertThatThrownBy(
                () -> channelService.create(new PrivateChannelCreateRequest(participantIds)))
                .isInstanceOf(DataIntegrityViolationException.class);
        then(channelMapper).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("update 성공: 공개 채널의 이름과 설명을 변경한다")
    void update_success() {
        // given
        Channel channel = new Channel(ChannelType.PUBLIC, "공지", "공지 채널");
        ChannelDto expected = channelDto(ChannelType.PUBLIC, "자유", "자유 채널");
        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
        given(channelMapper.toDto(channel)).willReturn(expected);

        // when
        ChannelDto result = channelService.update(channelId,
                new PublicChannelUpdateRequest("자유", "자유 채널"));

        // then
        assertThat(result).isEqualTo(expected);
        assertThat(channel.getName()).isEqualTo("자유");
        assertThat(channel.getDescription()).isEqualTo("자유 채널");
    }

    @Test
    @DisplayName("update 실패: 비공개 채널은 수정할 수 없다")
    void update_privateChannel_fail() {
        // given
        Channel channel = new Channel(ChannelType.PRIVATE, null, null);
        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));

        // when & then
        assertThatThrownBy(() -> channelService.update(channelId,
                new PublicChannelUpdateRequest("자유", "자유 채널")))
                .isInstanceOf(PrivateChannelUpdateException.class);
        assertThat(channel.getName()).isNull();
    }

    @Test
    @DisplayName("update 실패: 존재하지 않는 채널이면 예외가 발생한다")
    void update_channelNotFound_fail() {
        // given
        given(channelRepository.findById(channelId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> channelService.update(channelId,
                new PublicChannelUpdateRequest("자유", "자유 채널")))
                .isInstanceOf(ChannelNotFoundException.class);
    }

    @Test
    @DisplayName("delete 성공: 채널의 메시지와 읽음 상태까지 삭제한다")
    void delete_success() {
        // given
        given(channelRepository.existsById(channelId)).willReturn(true);

        // when
        channelService.delete(channelId);

        // then
        then(messageRepository).should().deleteAllByChannelId(channelId);
        then(readStatusRepository).should().deleteAllByChannelId(channelId);
        then(channelRepository).should().deleteById(channelId);
    }

    @Test
    @DisplayName("delete 실패: 존재하지 않는 채널이면 예외가 발생한다")
    void delete_channelNotFound_fail() {
        // given
        given(channelRepository.existsById(channelId)).willReturn(false);

        // when & then
        assertThatThrownBy(() -> channelService.delete(channelId))
                .isInstanceOf(ChannelNotFoundException.class);
        then(messageRepository).shouldHaveNoInteractions();
        then(channelRepository).should(never()).deleteById(any());
    }

    @Test
    @DisplayName("findAllByUserId 성공: 공개 채널과 참여 중인 비공개 채널을 조회한다")
    void findAllByUserId_success() {
        // given
        UUID userId = UUID.randomUUID();
        User user = new User("woody", "woody@test.com", "password", null);
        Channel publicChannel = new Channel(ChannelType.PUBLIC, "공지", "공지 채널");
        Channel privateChannel = new Channel(ChannelType.PRIVATE, null, null);
        ReflectionTestUtils.setField(privateChannel, "id", channelId);
        ChannelDto publicDto = channelDto(ChannelType.PUBLIC, "공지", "공지 채널");
        ChannelDto privateDto = channelDto(ChannelType.PRIVATE, null, null);
        given(readStatusRepository.findAllByUserId(userId))
                .willReturn(List.of(new ReadStatus(user, privateChannel, Instant.now())));
        given(channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of(channelId)))
                .willReturn(List.of(publicChannel, privateChannel));
        given(channelMapper.toDto(publicChannel)).willReturn(publicDto);
        given(channelMapper.toDto(privateChannel)).willReturn(privateDto);

        // when
        List<ChannelDto> result = channelService.findAllByUserId(userId);

        // then
        assertThat(result).containsExactly(publicDto, privateDto);
    }

    @Test
    @DisplayName("findAllByUserId 실패: 조회할 수 있는 채널이 없으면 빈 목록을 반환한다")
    void findAllByUserId_noChannels_returnsEmpty() {
        // given
        UUID userId = UUID.randomUUID();
        given(readStatusRepository.findAllByUserId(userId)).willReturn(List.of());
        given(channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of()))
                .willReturn(List.of());

        // when
        List<ChannelDto> result = channelService.findAllByUserId(userId);

        // then
        assertThat(result).isEmpty();
    }

    private ChannelDto channelDto(ChannelType type, String name, String description) {
        return new ChannelDto(channelId, type, name, description, List.of(), Instant.now());
    }
}