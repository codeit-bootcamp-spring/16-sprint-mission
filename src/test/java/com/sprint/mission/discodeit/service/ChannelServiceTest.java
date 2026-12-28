package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.channel.FindAllChannelsRequest;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.fixture.ChannelFixture;
import com.sprint.mission.discodeit.fixture.MessageFixture;
import com.sprint.mission.discodeit.fixture.ReadStatusFixture;
import com.sprint.mission.discodeit.fixture.UserFixture;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.mapper.PageableMapper;
import com.sprint.mission.discodeit.mapper.PageableMapperImpl;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.basic.BasicChannelService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatCode;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
public class ChannelServiceTest {
    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ReadStatusRepository readStatusRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private ChannelMapper channelMapper;

    @Spy
    private PageableMapper pageableMapper = new PageableMapperImpl();

    @InjectMocks
    private BasicChannelService channelService;

    @Test
    @DisplayName("공개 채널이 정상적으로 생성된다.")
    void createPublic_success() {
        // given
        PublicChannelCreateRequest request = ChannelFixture.createPublicChannelCreateRequest();
        ChannelDto expectedDto = ChannelFixture.createPublicChannelDto();
        Channel channel = ChannelFixture.createPublicChannel();

        given(channelRepository.save(any(Channel.class)))
                .willReturn(channel);
        given(channelMapper.toDto(any(Channel.class), anyList(), anyList()))
                .willReturn(expectedDto);

        // when
        ChannelDto channelDto = channelService.createPublic(request);

        // then
        then(channelRepository).should().save(any(Channel.class));

        assertThat(channelDto.type()).isEqualTo(ChannelType.PUBLIC);
        assertThat(channelDto.name()).isEqualTo(request.name());
        assertThat(channelDto.description()).isEqualTo(request.description());
        assertThat(channelDto.participants()).isEmpty();
    }

    @Test
    @DisplayName("공개 채널 생성 중 예외가 발생하면 채널 생성에 실패한다.")
    void createPublic_fail_saveException() {
        // given
        PublicChannelCreateRequest request = ChannelFixture.createPublicChannelCreateRequest();
        given(channelRepository.save(any(Channel.class)))
                .willThrow(new IllegalStateException());

        // when & then
        assertThatThrownBy(() -> channelService.createPublic(request))
                .isInstanceOf(IllegalStateException.class);

        then(channelRepository).should().save(any(Channel.class));
        then(channelMapper).should(never())
                .toDto(any(Channel.class), anyList(), anyList());
    }

    @Test
    @DisplayName("참여자들과 함께 비공개 채널이 정상적으로 생성된다.")
    void createPrivate_success() {
        // given
        User user1 = UserFixture.createUserWithNameAndEmail("김코드", "kimcode1234@codeit.com");
        User user2 = UserFixture.createUserWithNameAndEmail("이자바", "leejava5678@codeit.com");

        List<UUID> participantIds = List.of(user1.getId(), user2.getId());
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(participantIds);

        Channel channel = ChannelFixture.createPrivateChannel();
        List<User> users = List.of(user1, user2);

        ChannelDto expectedDto = ChannelFixture.createPrivateChannelDto();

        given(userRepository.findAllByIdIn(participantIds))
                .willReturn(users);
        given(channelRepository.save(any(Channel.class)))
                .willReturn(channel);
        given(readStatusRepository.saveAll(anyList()))
                .willAnswer(invocation -> invocation.getArgument(0));
        given(channelMapper.toDto(any(Channel.class), anyList(), anyList()))
                .willReturn(expectedDto);

        // when
        ChannelDto channelDto = channelService.createPrivate(request);

        // then
        then(userRepository).should().findAllByIdIn(participantIds);
        then(channelRepository).should().save(any(Channel.class));
        then(readStatusRepository).should().saveAll(anyList());

        assertThat(channelDto.type()).isEqualTo(ChannelType.PRIVATE);
        assertThat(channelDto.participants()).isEmpty();
    }

    @Test
    @DisplayName("존재하지 않는 참여자가 포함된 경우 비공개 채널 생성에 실패한다.")
    void createPrivate_fail_userNotFound() {
        // given
        User user1 = UserFixture.createUserWithNameAndEmail("김코드", "kimcode1234@codeit.com");
        User user2 = UserFixture.createUserWithNameAndEmail("이자바", "leejava5678@codeit.com");

        List<UUID> participantIds = List.of(user1.getId(), user2.getId());
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(participantIds);

        given(userRepository.findAllByIdIn(participantIds))
                .willReturn(List.of(user1));

        // when & then
        assertThatThrownBy(() -> channelService.createPrivate(request))
                .isInstanceOf(UserNotFoundException.class);

        then(userRepository).should().findAllByIdIn(participantIds);
        then(channelRepository).should(never()).save(any(Channel.class));
        then(readStatusRepository).should(never()).saveAll(anyList());
        then(channelMapper).should(never())
                .toDto(any(Channel.class), anyList(), anyList());
    }

    @Test
    @DisplayName("공개 채널의 이름과 설명이 정상적으로 수정된다.")
    void update_success() {
        // given
        Channel channel = ChannelFixture.createPublicChannel();
        PublicChannelUpdateRequest request = ChannelFixture.createPublicChannelUpdateRequest();

        UUID channelId = UUID.randomUUID();

        List<ReadStatus> readStatuses = List.of();
        List<Message> lastMessages = List.of();

        ChannelDto expected = ChannelFixture.createPublicChannelDto();

        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
        given(readStatusRepository.findAllByChannelIn(anyList())).willReturn(readStatuses);
        given(messageRepository.findLatestMessagesByChannels(anyList())).willReturn(lastMessages);
        given(channelMapper.toDto(channel, readStatuses, lastMessages)).willReturn(expected);

        // when
        ChannelDto channelDto = channelService.update(channelId, request);

        // then
        then(readStatusRepository).should().findAllByChannelIn(anyList());
        then(messageRepository).should().findLatestMessagesByChannels(anyList());

        assertThat(channel.getName()).isEqualTo(request.newName());
        assertThat(channel.getDescription()).isEqualTo(request.newDescription());

        assertThat(channelDto.name()).isEqualTo(expected.name());
        assertThat(channelDto.description()).isEqualTo(expected.description());
        assertThat(channelDto.type()).isEqualTo(ChannelType.PUBLIC);
    }

    @Test
    @DisplayName("비공개 채널 수정 요청 시 예외가 발생한다.")
    void update_fail_privateChannel() {
        // given
        Channel channel = ChannelFixture.createPrivateChannel();
        PublicChannelUpdateRequest request = ChannelFixture.createPublicChannelUpdateRequest();

        UUID channelId = UUID.randomUUID();

        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));

        // when & then
        assertThatThrownBy(() -> channelService.update(channelId, request))
                .isInstanceOf(PrivateChannelUpdateException.class);

        then(readStatusRepository).should(never()).findAllByChannelIn(anyList());
        then(messageRepository).should(never()).findLatestMessagesByChannels(anyList());
        then(channelMapper).should(never()).toDto(any(Channel.class), anyList(), anyList());
    }

    @Test
    @DisplayName("채널 삭제 성공")
    void deleteSuccess() {
        // given
        UUID channelId = UUID.randomUUID();
        Channel channel = ChannelFixture.createPublicChannel();
        List<Message> messages = List.of(MessageFixture.createMessage());
        List<ReadStatus> readStatuses = List.of(ReadStatusFixture.createReadStatus());

        given(channelRepository.findById(channelId))
                .willReturn(Optional.of(channel));
        given(messageRepository.findAllByChannelId(channelId))
                .willReturn(messages);
        given(readStatusRepository.findAllByChannelId(channelId))
                .willReturn(readStatuses);

        // when
        channelService.delete(channelId);

        // then
        then(messageRepository).should().deleteAll(messages);
        then(readStatusRepository).should().deleteAll(readStatuses);
        then(channelRepository).should().delete(channel);
    }

    @Test
    @DisplayName("존재하지 않는 채널 삭제 실패")
    void deleteFailWhenChannelNotFound() {
        // given
        UUID channelId = UUID.randomUUID();

        given(channelRepository.findById(channelId))
                .willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> channelService.delete(channelId))
                .isInstanceOf(ChannelNotFoundException.class);

        then(messageRepository).should(never()).findAllByChannelId(any());
        then(messageRepository).should(never()).deleteAll(anyList());
        then(readStatusRepository).should(never()).findAllByChannelId(any());
        then(readStatusRepository).should(never()).deleteAll(anyList());
        then(channelRepository).should(never()).delete(any(Channel.class));
    }

    @Test
    @DisplayName("사용자 ID로 채널 목록 조회 성공")
    void findAllByUserIdSuccess() {
        // given
        UUID userId = UUID.randomUUID();
        FindAllChannelsRequest request = new FindAllChannelsRequest(userId, null);
        Pageable pageable = PageRequest.of(0, 10);

        Channel channel = ChannelFixture.createPublicChannel();
        Slice<Channel> slice = new SliceImpl<>(List.of(channel), pageable, false);

        List<ReadStatus> readStatuses = List.of();
        List<Message> messages = List.of();

        given(channelRepository.findAllByUserIdWithCursor(
                eq(userId),
                any(Instant.class),
                eq(pageable)
        )).willReturn(slice);
        given(readStatusRepository.findAllByChannelIn(slice.getContent()))
                .willReturn(readStatuses);
        given(messageRepository.findLatestMessagesByChannels(slice.getContent()))
                .willReturn(messages);

        // when
        assertThatCode(() -> channelService.findAllByUserId(request, pageable))
                .doesNotThrowAnyException();

        // then
        then(channelRepository).should()
                .findAllByUserIdWithCursor(eq(userId), any(Instant.class), eq(pageable));
        then(readStatusRepository).should().findAllByChannelIn(slice.getContent());
        then(messageRepository).should().findLatestMessagesByChannels(slice.getContent());
    }

    @Test
    @DisplayName("존재하지 않는 사용자 ID로 채널 목록 조회 시 빈 목록 반환")
    void findAllByUserId_WhenUserNotExists_ReturnsEmptyList() {
        // given
        UUID invalidUserId = UUID.randomUUID();
        FindAllChannelsRequest request = new FindAllChannelsRequest(invalidUserId, null);
        Pageable pageable = PageRequest.of(0, 10);

        Slice<Channel> emptySlice = new SliceImpl<>(List.of(), pageable, false);
        given(channelRepository.findAllByUserIdWithCursor(
                eq(invalidUserId),
                any(Instant.class),
                eq(pageable)
        )).willReturn(emptySlice);

        // when
        PageResponse<ChannelDto> response = channelService.findAllByUserId(request, pageable);

        // then
        assertThat(response.content()).isEmpty();
        assertThat(response.hasNext()).isFalse();

        then(readStatusRepository).shouldHaveNoInteractions();
        then(messageRepository).shouldHaveNoInteractions();
    }
}
