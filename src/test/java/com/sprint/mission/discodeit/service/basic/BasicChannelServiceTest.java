package com.sprint.mission.discodeit.service.basic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
import com.sprint.mission.discodeit.mapper.ChannelMapper;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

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

    @Captor
    private ArgumentCaptor<Channel> channelCaptor;
    @Captor
    private ArgumentCaptor<List<ReadStatus>> readStatusesCaptor;

    @InjectMocks
    private BasicChannelService channelService;

    @Test
    @DisplayName("이름과 설명을 전달하면 공개 채널을 생성한다")
    void createPublicChannel() {
        // given
        PublicChannelCreateRequest request =
                new PublicChannelCreateRequest("general", "전체 공지");
        ChannelDto expected = new ChannelDto(
                UUID.randomUUID(), ChannelType.PUBLIC,
                request.name(), request.description(), List.of(), null);
        when(channelMapper.toDto(any(Channel.class))).thenReturn(expected);

        // when
        ChannelDto result = channelService.create(request);

        // then
        verify(channelRepository).save(channelCaptor.capture());
        Channel savedChannel = channelCaptor.getValue();

        assertEquals(ChannelType.PUBLIC, savedChannel.getType());
        assertEquals(request.name(), savedChannel.getName());
        assertEquals(request.description(), savedChannel.getDescription());
        verify(channelMapper).toDto(savedChannel);
        assertSame(expected, result);
    }

    @Test
    @DisplayName("공개 채널 저장에 실패하면 예외를 전달한다")
    void createPublicChannelWhenSaveFails() {
        // given
        PublicChannelCreateRequest request =
                new PublicChannelCreateRequest("general", "전체 공지");
        DataAccessResourceFailureException failure =
                new DataAccessResourceFailureException("채널 저장 실패");
        when(channelRepository.save(any(Channel.class))).thenThrow(failure);

        // when & then
        assertSame(failure, assertThrows(DataAccessResourceFailureException.class,
                () -> channelService.create(request)));
        verifyNoInteractions(channelMapper);
    }

    @Test
    @DisplayName("비공개 채널을 생성하면 참여자의 읽음 상태도 저장한다")
    void createPrivateChannel() {
        // given
        UUID participantId = UUID.randomUUID();
        PrivateChannelCreateRequest request =
                new PrivateChannelCreateRequest(List.of(participantId));
        User participant = new User("tester", "tester@test.com", "password", null);
        ChannelDto expected = new ChannelDto(
                UUID.randomUUID(), ChannelType.PRIVATE, null, null, List.of(), null);

        when(userRepository.findAllById(request.participantIds()))
                .thenReturn(List.of(participant));
        when(channelMapper.toDto(any(Channel.class))).thenReturn(expected);

        // when
        ChannelDto result = channelService.create(request);

        // then
        verify(channelRepository).save(channelCaptor.capture());
        Channel savedChannel = channelCaptor.getValue();
        assertEquals(ChannelType.PRIVATE, savedChannel.getType());

        verify(readStatusRepository).saveAll(readStatusesCaptor.capture());
        List<ReadStatus> savedReadStatuses = readStatusesCaptor.getValue();

        assertEquals(1, savedReadStatuses.size());
        assertSame(participant, savedReadStatuses.get(0).getUser());
        assertSame(savedChannel, savedReadStatuses.get(0).getChannel());
        verify(channelMapper).toDto(savedChannel);
        assertSame(expected, result);
    }

    @Test
    @DisplayName("비공개 채널의 읽음 상태 저장에 실패하면 예외를 전달한다")
    void createPrivateChannelWhenReadStatusSaveFails() {
        // given
        UUID participantId = UUID.randomUUID();
        PrivateChannelCreateRequest request =
                new PrivateChannelCreateRequest(List.of(participantId));
        User participant = new User("tester", "tester@test.com", "password", null);
        DataAccessResourceFailureException failure =
                new DataAccessResourceFailureException("읽음 상태 저장 실패");

        when(userRepository.findAllById(request.participantIds()))
                .thenReturn(List.of(participant));
        when(readStatusRepository.saveAll(any())).thenThrow(failure);

        // when & then
        assertSame(failure, assertThrows(DataAccessResourceFailureException.class,
                () -> channelService.create(request)));
        verifyNoInteractions(channelMapper);
    }

    @Test
    @DisplayName("공개 채널의 이름을 바꾸면 기존 설명은 유지된다")
    void updatePublicChannel() {
        // given
        UUID channelId = UUID.randomUUID();
        Channel channel = new Channel(ChannelType.PUBLIC, "general", "전체 공지");
        PublicChannelUpdateRequest request =
                new PublicChannelUpdateRequest("announcements", null);
        ChannelDto expected = new ChannelDto(
                channelId, ChannelType.PUBLIC, request.newName(), "전체 공지", List.of(), null);

        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(channelMapper.toDto(channel)).thenReturn(expected);

        // when
        ChannelDto result = channelService.update(channelId, request);

        // then
        assertEquals(request.newName(), channel.getName());
        assertEquals("전체 공지", channel.getDescription());
        assertSame(expected, result);
    }

    @Test
    @DisplayName("비공개 채널을 수정하면 예외가 발생한다")
    void updatePrivateChannel() {
        // given
        UUID channelId = UUID.randomUUID();
        Channel channel = new Channel(ChannelType.PRIVATE, null, null);
        PublicChannelUpdateRequest request =
                new PublicChannelUpdateRequest("announcements", null);
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));

        // when & then
        assertThrows(PrivateChannelUpdateException.class,
                () -> channelService.update(channelId, request));
        verifyNoInteractions(channelMapper);
    }

    @Test
    @DisplayName("채널을 삭제하면 메시지와 읽음 상태를 먼저 삭제한다")
    void deleteExistingChannel() {
        // given
        UUID channelId = UUID.randomUUID();
        when(channelRepository.existsById(channelId)).thenReturn(true);

        // when
        channelService.delete(channelId);

        // then
        InOrder deletionOrder = inOrder(
                messageRepository, readStatusRepository, channelRepository);
        deletionOrder.verify(messageRepository).deleteAllByChannelId(channelId);
        deletionOrder.verify(readStatusRepository).deleteAllByChannelId(channelId);
        deletionOrder.verify(channelRepository).deleteById(channelId);
    }

    @Test
    @DisplayName("존재하지 않는 채널을 삭제하면 예외가 발생한다")
    void deleteMissingChannel() {
        // given
        UUID channelId = UUID.randomUUID();
        when(channelRepository.existsById(channelId)).thenReturn(false);

        // when & then
        assertThrows(ChannelNotFoundException.class,
                () -> channelService.delete(channelId));
        verify(channelRepository, org.mockito.Mockito.never()).deleteById(channelId);
        verifyNoInteractions(messageRepository, readStatusRepository);
    }

    @Test
    @DisplayName("사용자별 조회에서 공개 채널과 참여 중인 비공개 채널을 반환한다")
    void findAllByUserId() {
        // given
        UUID userId = UUID.randomUUID();
        UUID privateChannelId = UUID.randomUUID();
        Channel publicChannel = new Channel(ChannelType.PUBLIC, "general", "전체 공지");
        Channel privateChannel = mock(Channel.class);
        User participant = new User("tester", "tester@test.com", "password", null);
        ReadStatus readStatus = new ReadStatus(participant, privateChannel, Instant.now());

        ChannelDto publicDto = new ChannelDto(
                UUID.randomUUID(), ChannelType.PUBLIC, "general", "전체 공지", List.of(), null);
        ChannelDto privateDto = new ChannelDto(
                privateChannelId, ChannelType.PRIVATE, null, null, List.of(), null);

        when(privateChannel.getId()).thenReturn(privateChannelId);
        when(readStatusRepository.findAllByUserId(userId)).thenReturn(List.of(readStatus));
        when(channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of(privateChannelId)))
                .thenReturn(List.of(publicChannel, privateChannel));
        when(channelMapper.toDto(publicChannel)).thenReturn(publicDto);
        when(channelMapper.toDto(privateChannel)).thenReturn(privateDto);

        // when
        List<ChannelDto> result = channelService.findAllByUserId(userId);

        // then
        assertEquals(List.of(publicDto, privateDto), result);
        verify(channelRepository).findAllByTypeOrIdIn(
                ChannelType.PUBLIC, List.of(privateChannelId));
    }

    @Test
    @DisplayName("참여 채널 조회에 실패하면 채널 목록을 조회하지 않는다")
    void findAllByUserIdWhenReadStatusLookupFails() {
        // given
        UUID userId = UUID.randomUUID();
        DataAccessResourceFailureException failure =
                new DataAccessResourceFailureException("읽음 상태 조회 실패");
        when(readStatusRepository.findAllByUserId(userId)).thenThrow(failure);

        // when & then
        assertSame(failure, assertThrows(DataAccessResourceFailureException.class,
                () -> channelService.findAllByUserId(userId)));
        verifyNoInteractions(channelRepository, channelMapper);
    }
}