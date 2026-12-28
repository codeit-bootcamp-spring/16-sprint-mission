package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ChannelServiceTest {

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private ReadStatusRepository readStatusRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ChannelMapper mapper;

    @InjectMocks
    private BasicChannelService channelService;

    @Test
    @DisplayName("Public 채널 생성 성공")
    void create_public_success_test() {
        // given
        ChannelDto.PublicCreateRequest request = new ChannelDto.PublicCreateRequest("김지태의 공개 채널",
                "김지태의 공개 채널입니다!");
        Channel channel = new Channel();
        ReflectionTestUtils.setField(channel, "id", UUID.randomUUID());
        ChannelDto.Response response = new ChannelDto.Response(channel.getId(), ChannelType.PUBLIC,
                "김지태의 공개 채널", "김지태의 공개 채널입니다!", List.of(), null);
        when(mapper.toEntity(request)).thenReturn(channel);
        when(channelRepository.save(channel)).thenReturn(channel);
        when(mapper.toDto(channel, List.of(), null)).thenReturn(response);

        // when
        ChannelDto.Response result = channelService.createPublicChannel(request);

        // then
        assertSame(response, result);
        assertEquals(ChannelType.PUBLIC, channel.getType());
    }

    @Test
    @DisplayName("참여자가 모두 존재할 경우 Private 채널 생성 성공")
    void create_private_success_test() {
        // given
        UUID channelId = UUID.randomUUID();
        List<UUID> participantIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        List<User> users = List.of(new User(), new User());
        Channel foundChannel = new Channel();
        ReflectionTestUtils.setField(foundChannel, "id", channelId);
        List<ReadStatus> foundReadStatuses = users.stream()
                .map(user -> createReadStatus(user, foundChannel))
                .toList();
        ChannelDto.Response response = createResponse(channelId, ChannelType.PRIVATE);
        when(userRepository.findAllById(participantIds)).thenReturn(users);
        givenChannelIdIssuedOnSave(channelId);
        when(readStatusRepository.findAllWithUserByChannelIdIn(List.of(channelId))).thenReturn(foundReadStatuses);
        when(mapper.toDto(any(Channel.class), eq(users), isNull())).thenReturn(response);

        // when
        ChannelDto.Response result = channelService.createPrivateChannel(participantIds);

        // then
        assertSame(response, result);

        ArgumentCaptor<Channel> channelCaptor = ArgumentCaptor.forClass(Channel.class);
        verify(channelRepository).save(channelCaptor.capture());
        Channel savedChannel = channelCaptor.getValue();
        assertEquals(ChannelType.PRIVATE, savedChannel.getType());

        ArgumentCaptor<ReadStatus> readStatusCaptor = ArgumentCaptor.forClass(ReadStatus.class);
        verify(readStatusRepository, times(2)).save(readStatusCaptor.capture());
        List<ReadStatus> savedReadStatuses = readStatusCaptor.getAllValues();
        assertEquals(users, savedReadStatuses.stream().map(ReadStatus::getUser).toList());
        savedReadStatuses.forEach(readStatus -> assertSame(savedChannel, readStatus.getChannel()));
    }

    @Test
    @DisplayName("중복된 참여자는 한 번만 등록하고 Private 채널 생성 성공")
    void create_private_duplicate_participant_success_test() {
        // given
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChannelDto.Response response = createResponse(channelId, ChannelType.PRIVATE);
        when(userRepository.findAllById(List.of(userId))).thenReturn(List.of(new User()));
        givenChannelIdIssuedOnSave(channelId);
        when(mapper.toDto(any(Channel.class), eq(List.of()), isNull())).thenReturn(response);

        // when
        ChannelDto.Response result = channelService.createPrivateChannel(List.of(userId, userId));

        // then
        assertSame(response, result);
        verify(readStatusRepository, times(1)).save(any(ReadStatus.class));
    }

    @Test
    @DisplayName("존재하지 않는 참여자가 있을 경우 Private 채널 생성 실패")
    void create_private_participant_not_found_fail_test() {
        // given
        UUID existingId = UUID.randomUUID();
        UUID missingId = UUID.randomUUID();
        List<UUID> participantIds = List.of(existingId, missingId);
        User existingUser = new User();
        ReflectionTestUtils.setField(existingUser, "id", existingId);
        when(userRepository.findAllById(participantIds)).thenReturn(List.of(existingUser));

        // when
        UserNotFoundException exception = assertThrows(UserNotFoundException.class,
                () -> channelService.createPrivateChannel(participantIds));

        // then
        assertEquals(List.of(missingId), exception.getDetails().get("userIds"));
        verifyNoInteractions(channelRepository, readStatusRepository);
    }

    @Test
    @DisplayName("해당 id의 유저가 존재할 경우 채널 목록 조회 성공")
    void find_all_success_test() {
        // given
        UUID userId = UUID.randomUUID();
        Channel publicChannel = createChannel(ChannelType.PUBLIC);
        Channel privateChannel = createChannel(ChannelType.PRIVATE);
        ChannelDto.Response publicResponse = createResponse(publicChannel.getId(), ChannelType.PUBLIC);
        ChannelDto.Response privateResponse = createResponse(privateChannel.getId(), ChannelType.PRIVATE);
        when(userRepository.existsById(userId)).thenReturn(true);
        when(channelRepository.findAllByUserId(userId)).thenReturn(List.of(publicChannel, privateChannel));
        when(mapper.toDto(publicChannel, List.of(), null)).thenReturn(publicResponse);
        when(mapper.toDto(privateChannel, List.of(), null)).thenReturn(privateResponse);

        // when
        List<ChannelDto.Response> result = channelService.findAllByUserId(userId);

        // then
        assertEquals(List.of(publicResponse, privateResponse), result);
    }

    @Test
    @DisplayName("조회된 채널이 없을 경우 빈 목록 반환")
    void find_all_empty_success_test() {
        // given
        UUID userId = UUID.randomUUID();
        when(userRepository.existsById(userId)).thenReturn(true);
        when(channelRepository.findAllByUserId(userId)).thenReturn(List.of());

        // when
        List<ChannelDto.Response> result = channelService.findAllByUserId(userId);

        // then
        assertTrue(result.isEmpty());
        verifyNoInteractions(readStatusRepository, messageRepository);
    }

    @Test
    @DisplayName("참여자 목록은 Private 채널에만 포함")
    void find_all_participants_only_private_test() {
        // given
        UUID userId = UUID.randomUUID();
        User participant = new User();
        Channel publicChannel = createChannel(ChannelType.PUBLIC);
        Channel privateChannel = createChannel(ChannelType.PRIVATE);
        ChannelDto.Response publicResponse = createResponse(publicChannel.getId(), ChannelType.PUBLIC);
        ChannelDto.Response privateResponse = createResponse(privateChannel.getId(), ChannelType.PRIVATE);
        when(userRepository.existsById(userId)).thenReturn(true);
        when(channelRepository.findAllByUserId(userId)).thenReturn(List.of(publicChannel, privateChannel));
        when(readStatusRepository.findAllWithUserByChannelIdIn(List.of(privateChannel.getId())))
                .thenReturn(List.of(createReadStatus(participant, privateChannel)));
        when(mapper.toDto(publicChannel, List.of(), null)).thenReturn(publicResponse);
        when(mapper.toDto(privateChannel, List.of(participant), null)).thenReturn(privateResponse);

        // when
        List<ChannelDto.Response> result = channelService.findAllByUserId(userId);

        // then
        assertEquals(List.of(publicResponse, privateResponse), result);
    }

    @Test
    @DisplayName("채널별 마지막 메시지 시각을 해당 채널에 포함")
    void find_all_last_message_at_test() {
        // given
        UUID userId = UUID.randomUUID();
        Instant lastMessageAt = Instant.parse("2026-01-01T00:00:00Z");
        Channel activeChannel = createChannel(ChannelType.PUBLIC);
        Channel emptyChannel = createChannel(ChannelType.PUBLIC);
        ChannelDto.Response activeResponse = createResponse(activeChannel.getId(), ChannelType.PUBLIC);
        ChannelDto.Response emptyResponse = createResponse(emptyChannel.getId(), ChannelType.PUBLIC);
        MessageRepository.ChannelLastMessageAt activeLastMessageAt =
                mock(MessageRepository.ChannelLastMessageAt.class);
        when(activeLastMessageAt.getChannelId()).thenReturn(activeChannel.getId());
        when(activeLastMessageAt.getLastMessageAt()).thenReturn(lastMessageAt);
        when(userRepository.existsById(userId)).thenReturn(true);
        when(channelRepository.findAllByUserId(userId)).thenReturn(List.of(activeChannel, emptyChannel));
        when(messageRepository.findLastMessageAtByChannelIdIn(List.of(activeChannel.getId(), emptyChannel.getId())))
                .thenReturn(List.of(activeLastMessageAt));
        when(mapper.toDto(activeChannel, List.of(), lastMessageAt)).thenReturn(activeResponse);
        when(mapper.toDto(emptyChannel, List.of(), null)).thenReturn(emptyResponse);

        // when
        List<ChannelDto.Response> result = channelService.findAllByUserId(userId);

        // then
        assertEquals(List.of(activeResponse, emptyResponse), result);
    }

    @Test
    @DisplayName("해당 id의 유저가 존재하지 않을 경우 채널 목록 조회 실패")
    void find_all_user_not_found_fail_test() {
        // given
        UUID userId = UUID.randomUUID();
        when(userRepository.existsById(userId)).thenReturn(false);

        // when, then
        assertThrows(UserNotFoundException.class, () -> channelService.findAllByUserId(userId));
        verifyNoInteractions(channelRepository);
    }

    @Test
    @DisplayName("Public 채널 수정 성공")
    void update_success_test() {
        // given
        Channel channel = createChannel(ChannelType.PUBLIC);
        ChannelDto.UpdateRequest request = new ChannelDto.UpdateRequest("새 이름", "새 설명");
        ChannelDto.Response response = createResponse(channel.getId(), ChannelType.PUBLIC);
        when(channelRepository.findById(channel.getId())).thenReturn(Optional.of(channel));
        when(channelRepository.save(channel)).thenReturn(channel);
        when(mapper.toDto(channel, List.of(), null)).thenReturn(response);

        // when
        ChannelDto.Response result = channelService.update(channel.getId(), request);

        // then
        assertSame(response, result);
        assertEquals("새 이름", channel.getName());
        assertEquals("새 설명", channel.getDescription());
    }

    @Test
    @DisplayName("보내지 않은 필드는 기존 값을 유지하고 수정 성공")
    void update_partial_success_test() {
        // given
        Channel channel = createChannel(ChannelType.PUBLIC);
        ChannelDto.UpdateRequest request = new ChannelDto.UpdateRequest("새 이름", null);
        ChannelDto.Response response = createResponse(channel.getId(), ChannelType.PUBLIC);
        when(channelRepository.findById(channel.getId())).thenReturn(Optional.of(channel));
        when(channelRepository.save(channel)).thenReturn(channel);
        when(mapper.toDto(channel, List.of(), null)).thenReturn(response);

        // when
        ChannelDto.Response result = channelService.update(channel.getId(), request);

        // then
        assertSame(response, result);
        assertEquals("새 이름", channel.getName());
        assertEquals("기존 설명", channel.getDescription());
    }

    @Test
    @DisplayName("해당 id의 채널이 존재하지 않을 경우 수정 실패")
    void update_channel_not_found_fail_test() {
        // given
        UUID channelId = UUID.randomUUID();
        ChannelDto.UpdateRequest request = new ChannelDto.UpdateRequest("새 이름", "새 설명");
        when(channelRepository.findById(channelId)).thenReturn(Optional.empty());

        // when, then
        assertThrows(ChannelNotFoundException.class, () -> channelService.update(channelId, request));
        verify(channelRepository, never()).save(any());
    }

    @Test
    @DisplayName("Private 채널일 경우 수정 실패")
    void update_private_fail_test() {
        // given
        Channel channel = createChannel(ChannelType.PRIVATE);
        ChannelDto.UpdateRequest request = new ChannelDto.UpdateRequest("새 이름", "새 설명");
        when(channelRepository.findById(channel.getId())).thenReturn(Optional.of(channel));

        // when, then
        assertThrows(PrivateChannelUpdateException.class,
                () -> channelService.update(channel.getId(), request));
        assertEquals("기존 이름", channel.getName());
        assertEquals("기존 설명", channel.getDescription());
        verify(channelRepository, never()).save(any());
    }

    @Test
    @DisplayName("해당 id의 채널이 존재할 경우 메시지와 함께 삭제 성공")
    void delete_success_test() {
        // given
        Channel channel = createChannel(ChannelType.PUBLIC);
        List<Message> messages = List.of(new Message(), new Message());
        when(channelRepository.findById(channel.getId())).thenReturn(Optional.of(channel));
        when(messageRepository.findAllByChannelIdOrderByCreatedAtAsc(channel.getId())).thenReturn(messages);

        // when
        channelService.delete(channel.getId());

        // then
        // DB의 연쇄 삭제에 맡기면 첨부파일이 남으므로 채널보다 메시지를 먼저 지운다
        InOrder inOrder = inOrder(messageRepository, channelRepository);
        inOrder.verify(messageRepository).deleteAll(messages);
        inOrder.verify(channelRepository).delete(channel);
    }

    @Test
    @DisplayName("해당 id의 채널이 존재하지 않을 경우 삭제 실패")
    void delete_channel_not_found_fail_test() {
        // given
        UUID channelId = UUID.randomUUID();
        when(channelRepository.findById(channelId)).thenReturn(Optional.empty());

        // when, then
        assertThrows(ChannelNotFoundException.class, () -> channelService.delete(channelId));
        verify(channelRepository, never()).delete(any());
        verifyNoInteractions(messageRepository);
    }

    // 서비스가 만든 채널에 DB처럼 ID를 발급한다
    private void givenChannelIdIssuedOnSave(UUID channelId) {
        when(channelRepository.save(any(Channel.class))).thenAnswer(invocation -> {
            Channel channel = invocation.getArgument(0);
            ReflectionTestUtils.setField(channel, "id", channelId);
            return channel;
        });
    }

    private Channel createChannel(ChannelType type) {
        Channel channel = new Channel();
        ReflectionTestUtils.setField(channel, "id", UUID.randomUUID());
        channel.setType(type);
        channel.setName("기존 이름");
        channel.setDescription("기존 설명");
        return channel;
    }

    private ReadStatus createReadStatus(User user, Channel channel) {
        ReadStatus readStatus = new ReadStatus();
        readStatus.setUser(user);
        readStatus.setChannel(channel);
        return readStatus;
    }

    private ChannelDto.Response createResponse(UUID channelId, ChannelType type) {
        return new ChannelDto.Response(channelId, type, null, null, List.of(), null);
    }
}
