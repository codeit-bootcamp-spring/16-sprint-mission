package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.exception.channel.PublicChannelNameDuplicateException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BasicChannelServiceTest {

    @Mock
    ChannelRepository channelRepository;
    @Mock
    MessageRepository messageRepository;
    @Mock
    ReadStatusRepository readStatusRepository;
    @Mock
    UserRepository userRepository;
    @Mock
    ChannelMapper channelMapper;

    @InjectMocks
    BasicChannelService channelService;

    @Test
    @DisplayName("Public 채널 성공 테스트")
    void createPulicChannelSuccess() {
        // given
        PublicChannelCreateRequest request =
                new PublicChannelCreateRequest("public channel", "공용 채널입니다.");
        ChannelDto expected = new ChannelDto(
                UUID.randomUUID(), ChannelType.PUBLIC, "public channel", "공용 채널입니다.",
                List.of(), Instant.MIN);

        when(channelMapper.toDto(any(Channel.class))).thenReturn(expected);

        // when
        ChannelDto result = channelService.create(request);
        // then
        assertThat(result).isEqualTo(expected);
        verify(channelRepository).save(any(Channel.class));
    }

    @Captor
    ArgumentCaptor<List<ReadStatus>> readStatusCaptor;

    @Test
    @DisplayName("Private 채널 생성 성공 테스트")
    void createPrivateChannelSuccess() {
        // given
        UUID userId = UUID.randomUUID();
        User user = new User("tester", "test@test.com", "password123", null);
        UserDto participant =
                new UserDto(userId, "tester", "test@test.com", null, true);
        PrivateChannelCreateRequest request =
                new PrivateChannelCreateRequest(List.of(participant.id()));
        ChannelDto expected = new ChannelDto(
                UUID.randomUUID(), ChannelType.PRIVATE, null, null,
                List.of(participant), Instant.MIN);

        when(userRepository.findAllById(List.of(participant.id()))).thenReturn(List.of(user));
        when(channelMapper.toDto(any(Channel.class))).thenReturn(expected);
        // when
        ChannelDto result = channelService.create(request);
        // then
        assertThat(result).isEqualTo(expected);
        verify(channelRepository).save(any(Channel.class));
        verify(readStatusRepository).saveAll(readStatusCaptor.capture());
        assertThat(readStatusCaptor.getValue()).hasSize(1);
    }

    @Test
    @DisplayName("Public 채널 생성 실패 테스트 - 채널 이름 중복")
    void createPublicChannelFailByChannelName() {
        // given
        PublicChannelCreateRequest request =
                new PublicChannelCreateRequest("public channel", "공용 채널입니다.");

        when(channelRepository.existsByChannelName("public channel")).thenReturn(true);
        // when, then
        assertThrows(PublicChannelNameDuplicateException.class,
                () -> channelService.create(request));

        verify(channelRepository, never()).save(any(Channel.class));
    }

    @Test
    @DisplayName("Private 채널 생성 실패 테스트 - 상대 회원이 없음")
    void createPrivateChannelFailByNotExistsUser() {
        // given
        UUID userId = UUID.randomUUID();
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of(userId));
        when(userRepository.findAllById(List.of(userId))).thenReturn(List.of());
        // when, then
        assertThrows(UserNotFoundException.class,
                () -> channelService.create(request));
        verify(channelRepository, never()).save(any(Channel.class));
    }

    @Test
    @DisplayName("Public 채널 수정 성공 테스트")
    void updatePublicChannelSuccess() {
        // given
        UUID channelId = UUID.randomUUID();
        Channel channel = new Channel(ChannelType.PUBLIC, "public channel", "공용 채널입니다.");
        PublicChannelUpdateRequest request =
                new PublicChannelUpdateRequest("update public channel", "공용 채널 업데이트");
        ChannelDto expected =
                new ChannelDto(channelId, ChannelType.PUBLIC, "update public channel",
                        "공용 채널 업데이트", List.of(), Instant.MIN);
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(channelRepository.existsByChannelName("update public channel")).thenReturn(false);
        when(channelMapper.toDto(channel)).thenReturn(expected);

        // when
        ChannelDto result = channelService.update(channelId, request);

        // thwn
        assertThat(result).isEqualTo(expected);
        assertThat(channel.getName()).isEqualTo("update public channel");
        assertThat(channel.getDescription()).isEqualTo("공용 채널 업데이트");
    }

    @Test
    @DisplayName("Public 채널 수정 실패 테스트 - 채널 이름 중복")
    void updatePublicChannelFailByChannelName() {
        // given
        UUID channelId = UUID.randomUUID();
        Channel channel = new Channel(ChannelType.PUBLIC, "public channel", "공용 채널입니다.");
        PublicChannelUpdateRequest request =
                new PublicChannelUpdateRequest("update public channel", "공용 채널 업데이트");
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(channelRepository.existsByChannelName("update public channel")).thenReturn(true);

        // when, then
        assertThrows(PublicChannelNameDuplicateException.class,
                () -> channelService.update(channelId, request));
        assertThat(channel.getName()).isEqualTo("public channel");
        assertThat(channel.getDescription()).isEqualTo("공용 채널입니다.");
    }

    @Test
    @DisplayName("Private 채널 수정 실패 테스트")
    void updatePrivateChannelFail() {
        // given
        UUID channelId = UUID.randomUUID();
        Channel channel = new Channel(ChannelType.PRIVATE, null, null);
        PublicChannelUpdateRequest request =
                new PublicChannelUpdateRequest("update channel", "채널 업데이트");
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));

        // when, then
        assertThrows(PrivateChannelUpdateException.class,
                () -> channelService.update(channelId, request));

        assertThat(channel.getName()).isNull();
        assertThat(channel.getDescription()).isNull();
    }

    @Test
    @DisplayName("채널 삭제 성공 테스트")
    void deleteChannelSuccess() {
        // given
        UUID channelId = UUID.randomUUID();
        when(channelRepository.existsById(channelId)).thenReturn(true);

        // when
        channelService.delete(channelId);

        // then
        verify(messageRepository).deleteAllByChannelId(channelId);
        verify(readStatusRepository).deleteAllByChannelId(channelId);
        verify(channelRepository).deleteById(channelId);
    }

    @Test
    @DisplayName("채널 삭제 실패 테스트 - 해당 채널이 없음")
    void deleteChannelFailByNotExist() {
        // given
        UUID channelId = UUID.randomUUID();
        when(channelRepository.existsById(channelId)).thenReturn(false);
        // when, then
        assertThrows(ChannelNotFoundException.class,
                () -> channelService.delete(channelId));
        verify(channelRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("사용자별 채널 목록 조회 성공 테스트")
    void findAllByUserIdSuccess() {
        // given
        UUID userId = UUID.randomUUID();
        UUID privateChannelId = UUID.randomUUID();
        User user = new User("tester", "test@test.com", "password123", null);

        Channel publicChannel = new Channel(ChannelType.PUBLIC, "public channel", "공용 채널입니다.");
        Channel privateChannel = new Channel(ChannelType.PRIVATE, null, null);
        ReflectionTestUtils.setField(privateChannel, "id", privateChannelId);

        ReadStatus readStatus = new ReadStatus(user, privateChannel, Instant.now());

        ChannelDto publicDto = new ChannelDto(UUID.randomUUID(), ChannelType.PUBLIC,
                "public channel", "공용 채널입니다.", List.of(), Instant.MIN);
        ChannelDto privateDto = new ChannelDto(privateChannelId, ChannelType.PRIVATE,
                null, null, List.of(), Instant.MIN);

        when(readStatusRepository.findAllByUserId(userId)).thenReturn(List.of(readStatus));
        when(channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of(privateChannelId)))
                .thenReturn(List.of(publicChannel, privateChannel));
        when(channelMapper.toDto(publicChannel)).thenReturn(publicDto);
        when(channelMapper.toDto(privateChannel)).thenReturn(privateDto);

        // when
        List<ChannelDto> result = channelService.findAllByUserId(userId);

        // then
        assertThat(result).containsExactly(publicDto, privateDto);
    }

}