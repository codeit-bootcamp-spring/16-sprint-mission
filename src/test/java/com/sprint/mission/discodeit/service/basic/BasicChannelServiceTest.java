package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.EntityValidationException;
import com.sprint.mission.discodeit.dto.channel.ChannelDto;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelCannotBeUpdatedException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.DataCleanupService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BasicChannelServiceTest {

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private ReadStatusRepository readStatusRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DataCleanupService dataCleanupService;

    @Mock
    private ChannelMapper channelMapper;

    @InjectMocks
    private BasicChannelService channelService;

    private final UUID channelId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    private Channel publicChannel;
    private Channel privateChannel;
    private User user;

    @BeforeEach
    void setUp() {
        publicChannel = new Channel(
                ChannelType.PUBLIC,
                "일반 채널",
                "테스트 채널입니다."
        );

        privateChannel = new Channel(
                ChannelType.PRIVATE,
                null,
                null
        );

        user = new User(
                "testUser",
                "password123",
                "test@example.com"
        );
    }

    // ==================== 공개 채널 생성 ====================

    @Test
    @DisplayName("공개 채널 생성에 성공한다")
    void createPublicChannel_success() {
        // given
        PublicChannelCreateRequest request =
                PublicChannelCreateRequest.builder()
                        .name("일반 채널")
                        .description("테스트 채널입니다.")
                        .build();

        ChannelDto expected = ChannelDto.builder()
                .id(channelId)
                .type(ChannelType.PUBLIC)
                .name(request.name())
                .description(request.description())
                .build();

        when(channelRepository.save(any(Channel.class)))
                .thenReturn(publicChannel);

        when(channelMapper.channelToChannelDto(publicChannel))
                .thenReturn(expected);

        // when
        ChannelDto result = channelService.createPublicChannel(request);

        // then
        assertEquals(expected, result);
        assertEquals(ChannelType.PUBLIC, result.type());

        verify(channelRepository).save(any(Channel.class));
        verify(channelMapper).channelToChannelDto(publicChannel);
    }

    @Test
    @DisplayName("채널 이름이 비어 있으면 공개 채널 생성에 실패한다")
    void createPublicChannel_invalidName() {
        // given
        PublicChannelCreateRequest request =
                PublicChannelCreateRequest.builder()
                        .name("   ")
                        .description("테스트 채널입니다.")
                        .build();

        // when & then
        assertThrows(
                EntityValidationException.class,
                () -> channelService.createPublicChannel(request)
        );

        verify(channelRepository, never()).save(any(Channel.class));
    }

    // ==================== 비공개 채널 생성 ====================

    @Test
    @DisplayName("비공개 채널 생성 및 참여자 등록에 성공한다")
    void createPrivateChannel_success() {
        // given
        User savedUser = mock(User.class);
        Channel savedChannel = mock(Channel.class);

        PrivateChannelCreateRequest request =
                PrivateChannelCreateRequest.builder()
                        .participantIds(List.of(userId))
                        .build();

        ChannelDto expected = ChannelDto.builder()
                .id(channelId)
                .type(ChannelType.PRIVATE)
                .build();

        ReadStatus readStatus = new ReadStatus(
                savedUser, savedChannel, null
        );

        when(savedUser.getId()).thenReturn(userId);
        when(savedChannel.getId()).thenReturn(channelId);

        when(channelRepository.save(any(Channel.class)))
                .thenReturn(savedChannel);

        when(channelMapper.channelToChannelDto(savedChannel))
                .thenReturn(expected);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(savedUser));

        when(readStatusRepository.findByUserIdAndChannelId(
                userId, channelId))
                .thenReturn(Optional.empty());

        when(readStatusRepository.save(any(ReadStatus.class)))
                .thenReturn(readStatus);

        // when
        ChannelDto result = channelService.createPrivateChannel(request);

        // then
        assertEquals(expected, result);
        assertEquals(ChannelType.PRIVATE, result.type());

        verify(channelRepository).save(any(Channel.class));
        verify(userRepository).findById(userId);

        verify(readStatusRepository)
                .findByUserIdAndChannelId(userId, channelId);

        verify(readStatusRepository).save(any(ReadStatus.class));
        verify(channelMapper).channelToChannelDto(savedChannel);
    }

    @Test
    @DisplayName("존재하지 않는 참여자로 비공개 채널을 생성하면 예외가 발생한다")
    void createPrivateChannel_userNotFound() {
        // given
        PrivateChannelCreateRequest request =
                PrivateChannelCreateRequest.builder()
                        .participantIds(List.of(userId))
                        .build();

        ChannelDto expected = ChannelDto.builder()
                .id(channelId)
                .type(ChannelType.PRIVATE)
                .build();

        when(channelRepository.save(any(Channel.class)))
                .thenReturn(privateChannel);

        when(channelMapper.channelToChannelDto(privateChannel))
                .thenReturn(expected);

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(
                UserNotFoundException.class,
                () -> channelService.createPrivateChannel(request)
        );

        verify(readStatusRepository, never())
                .save(any(ReadStatus.class));
    }

    // ==================== 채널 수정 ====================

    @Test
    @DisplayName("공개 채널 수정에 성공한다")
    void updateChannel_success() {
        // given
        PublicChannelUpdateRequest request =
                PublicChannelUpdateRequest.builder()
                        .newName("수정된 채널")
                        .newDescription("수정된 채널 설명입니다.")
                        .build();

        ChannelDto expected = ChannelDto.builder()
                .id(channelId)
                .type(ChannelType.PUBLIC)
                .name(request.newName())
                .description(request.newDescription())
                .build();

        when(channelRepository.findById(channelId))
                .thenReturn(Optional.of(publicChannel));

        when(channelMapper.channelToChannelDto(publicChannel))
                .thenReturn(expected);

        // when
        ChannelDto result = channelService.updateChannel(
                channelId, request
        );

        // then
        assertEquals(expected, result);
        assertEquals(request.newName(), publicChannel.getName());
        assertEquals(
                request.newDescription(),
                publicChannel.getDescription()
        );

        verify(channelRepository).findById(channelId);
        verify(channelMapper).channelToChannelDto(publicChannel);
    }

    @Test
    @DisplayName("존재하지 않는 채널을 수정하면 예외가 발생한다")
    void updateChannel_channelNotFound() {
        // given
        PublicChannelUpdateRequest request =
                PublicChannelUpdateRequest.builder()
                        .newName("수정된 채널")
                        .build();

        when(channelRepository.findById(channelId))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(
                ChannelNotFoundException.class,
                () -> channelService.updateChannel(channelId, request)
        );
    }

    @Test
    @DisplayName("비공개 채널을 수정하면 예외가 발생한다")
    void updateChannel_privateChannelCannotBeUpdated() {
        // given
        PublicChannelUpdateRequest request =
                PublicChannelUpdateRequest.builder()
                        .newName("수정된 채널")
                        .build();

        when(channelRepository.findById(channelId))
                .thenReturn(Optional.of(privateChannel));

        // when & then
        assertThrows(
                PrivateChannelCannotBeUpdatedException.class,
                () -> channelService.updateChannel(channelId, request)
        );

        verify(channelMapper, never())
                .channelToChannelDto(any(Channel.class));
    }

    // ==================== 채널 삭제 ====================

    @Test
    @DisplayName("채널 삭제에 성공한다")
    void deleteChannel_success() {
        // when
        channelService.deleteChannel(channelId);

        // then
        verify(dataCleanupService).deleteChannelData(channelId);
    }

    @Test
    @DisplayName("존재하지 않는 채널을 삭제하면 예외가 발생한다")
    void deleteChannel_channelNotFound() {
        // given
        doThrow(new ChannelNotFoundException(channelId))
                .when(dataCleanupService)
                .deleteChannelData(channelId);

        // when & then
        assertThrows(
                ChannelNotFoundException.class,
                () -> channelService.deleteChannel(channelId)
        );

        verify(dataCleanupService).deleteChannelData(channelId);
    }

    // ==================== 사용자별 채널 조회 ====================

    @Test
    @DisplayName("공개 채널과 사용자가 참여한 비공개 채널을 조회한다")
    void findAccessibleChannelsByUserId_success() {
        // given
        ReadStatus publicReadStatus = new ReadStatus(
                user, publicChannel, null
        );

        ReadStatus privateReadStatus = new ReadStatus(
                user, privateChannel, null
        );

        ChannelDto publicChannelDto = ChannelDto.builder()
                .id(channelId)
                .type(ChannelType.PUBLIC)
                .name(publicChannel.getName())
                .description(publicChannel.getDescription())
                .build();

        ChannelDto privateChannelDto = ChannelDto.builder()
                .id(UUID.randomUUID())
                .type(ChannelType.PRIVATE)
                .build();

        List<ChannelDto> expected = List.of(
                publicChannelDto,
                privateChannelDto
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(channelRepository.findByType(ChannelType.PUBLIC))
                .thenReturn(List.of(publicChannel));

        when(readStatusRepository.findByUserId(userId))
                .thenReturn(List.of(
                        publicReadStatus,
                        privateReadStatus
                ));

        when(channelMapper.channelsToChannelDtos(
                List.of(publicChannel, privateChannel)))
                .thenReturn(expected);

        // when
        List<ChannelDto> result =
                channelService.findAccessibleChannelsByUserId(userId);

        // then
        assertEquals(expected, result);
        assertEquals(2, result.size());

        verify(userRepository).findById(userId);
        verify(channelRepository).findByType(ChannelType.PUBLIC);
        verify(readStatusRepository).findByUserId(userId);

        verify(channelMapper).channelsToChannelDtos(
                List.of(publicChannel, privateChannel)
        );
    }

    @Test
    @DisplayName("존재하지 않는 사용자의 채널을 조회하면 예외가 발생한다")
    void findAccessibleChannelsByUserId_userNotFound() {
        // given
        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(
                UserNotFoundException.class,
                () -> channelService.findAccessibleChannelsByUserId(userId)
        );

        verify(channelRepository, never())
                .findByType(ChannelType.PUBLIC);
    }
}
