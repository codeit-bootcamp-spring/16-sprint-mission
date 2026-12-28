package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.UserDto;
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
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.mapper.ChannelMapperImpl;
import com.sprint.mission.discodeit.mapper.PageableMapper;
import com.sprint.mission.discodeit.mapper.PageableMapperImpl;
import com.sprint.mission.discodeit.mapper.UserMapperImpl;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.basic.BasicChannelService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

    @Spy
    private ChannelMapper channelMapper = new ChannelMapperImpl();

    @Spy
    private PageableMapper pageableMapper = new PageableMapperImpl();

    @InjectMocks
    private BasicChannelService channelService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                channelMapper, "userMapper", new UserMapperImpl(new BinaryContentMapperImpl()));
    }

    // ===== 생성 =====

    @Test
    @DisplayName("공개 채널을 생성한다")
    void createPublic_success() {
        // given
        PublicChannelCreateRequest request = ChannelFixture.defaultCreateRequest();
        Channel channel = ChannelFixture.builder().id(UUID.randomUUID()).build();
        given(channelRepository.save(any(Channel.class))).willReturn(channel);

        // when
        ChannelDto result = channelService.createPublic(request);

        // then
        assertThat(result.id()).isEqualTo(channel.getId());
        assertThat(result.type()).isEqualTo(ChannelType.PUBLIC);
        assertThat(result.name()).isEqualTo(request.name());
        assertThat(result.participants()).isEmpty();
    }

    @Test
    @DisplayName("저장 중 예외가 발생하면 공개 채널 생성에 실패한다")
    void createPublic_fail_saveException() {
        // given
        PublicChannelCreateRequest request = ChannelFixture.defaultCreateRequest();
        given(channelRepository.save(any(Channel.class))).willThrow(new IllegalStateException());

        // when & then
        assertThatThrownBy(() -> channelService.createPublic(request))
                .isInstanceOf(IllegalStateException.class);

        // then
        then(channelMapper).should(never()).toDto(any(Channel.class), anyList(), anyList());
    }

    @Test
    @DisplayName("참여자들과 함께 비공개 채널을 생성한다")
    void createPrivate_success() {
        // given
        User kim = UserFixture.builder().id(UUID.randomUUID()).build();
        User lee = UserFixture.builder().id(UUID.randomUUID()).username("이자바").build();
        List<UUID> participantIds = List.of(kim.getId(), lee.getId());
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(participantIds);
        Channel channel = ChannelFixture.builder().id(UUID.randomUUID()).type(ChannelType.PRIVATE).build();

        given(userRepository.findAllByIdIn(participantIds)).willReturn(List.of(kim, lee));
        given(channelRepository.save(any(Channel.class))).willReturn(channel);

        // when
        ChannelDto result = channelService.createPrivate(request);

        // then
        then(readStatusRepository).should().saveAll(anyList());
        assertThat(result.type()).isEqualTo(ChannelType.PRIVATE);
        assertThat(result.participants()).extracting(UserDto::id)
                .containsExactly(kim.getId(), lee.getId());
    }

    @Test
    @DisplayName("존재하지 않는 참여자가 있으면 비공개 채널 생성에 실패한다")
    void createPrivate_fail_userNotFound() {
        // given
        UUID userId = UUID.randomUUID();
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of(userId));
        given(userRepository.findAllByIdIn(List.of(userId))).willReturn(List.of());

        // when & then
        assertThatThrownBy(() -> channelService.createPrivate(request))
                .isInstanceOf(UserNotFoundException.class);

        // then
        then(channelRepository).should(never()).save(any(Channel.class));
    }

    // ===== 수정 =====

    @Test
    @DisplayName("공개 채널의 이름과 설명을 수정한다")
    void update_success() {
        // given
        Channel channel = ChannelFixture.builder().id(UUID.randomUUID()).build();
        PublicChannelUpdateRequest request = ChannelFixture.defaultUpdateRequest();
        given(channelRepository.findById(channel.getId())).willReturn(Optional.of(channel));

        // when
        ChannelDto result = channelService.update(channel.getId(), request);

        // then
        assertThat(result.name()).isEqualTo(request.newName());
        assertThat(result.description()).isEqualTo(request.newDescription());
    }

    @Test
    @DisplayName("비공개 채널은 수정할 수 없다")
    void update_fail_privateChannel() {
        // given
        Channel channel = ChannelFixture.builder().id(UUID.randomUUID()).type(ChannelType.PRIVATE).build();
        PublicChannelUpdateRequest request = ChannelFixture.defaultUpdateRequest();
        given(channelRepository.findById(channel.getId())).willReturn(Optional.of(channel));

        // when & then
        assertThatThrownBy(() -> channelService.update(channel.getId(), request))
                .isInstanceOf(PrivateChannelUpdateException.class);

        // then
        then(channelMapper).should(never()).toDto(any(Channel.class), anyList(), anyList());
    }

    // ===== 삭제 =====

    @Test
    @DisplayName("채널과 연관 데이터를 삭제한다")
    void delete_success() {
        // given
        Channel channel = ChannelFixture.builder().id(UUID.randomUUID()).build();
        List<Message> messages = List.of(MessageFixture.defaultMessage());
        List<ReadStatus> readStatuses = List.of(ReadStatusFixture.defaultReadStatus());

        given(channelRepository.findById(channel.getId())).willReturn(Optional.of(channel));
        given(messageRepository.findAllByChannelId(channel.getId())).willReturn(messages);
        given(readStatusRepository.findAllByChannelId(channel.getId())).willReturn(readStatuses);

        // when
        channelService.delete(channel.getId());

        // then
        then(messageRepository).should().deleteAll(messages);
        then(readStatusRepository).should().deleteAll(readStatuses);
        then(channelRepository).should().delete(channel);
    }

    @Test
    @DisplayName("존재하지 않는 채널은 삭제할 수 없다")
    void delete_fail_notFound() {
        // given
        UUID channelId = UUID.randomUUID();
        given(channelRepository.findById(channelId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> channelService.delete(channelId))
                .isInstanceOf(ChannelNotFoundException.class);

        // then
        then(channelRepository).should(never()).delete(any(Channel.class));
    }

    // ===== 목록 조회 =====

    @Test
    @DisplayName("사용자가 조회할 수 있는 채널 목록을 반환한다")
    void findAllByUserId_success() {
        // given
        UUID userId = UUID.randomUUID();
        FindAllChannelsRequest request = new FindAllChannelsRequest(userId, null);
        Pageable pageable = PageRequest.of(0, 10);
        Channel channel = ChannelFixture.builder().id(UUID.randomUUID()).build();

        given(channelRepository.findAllByUserIdWithCursor(eq(userId), any(Instant.class), eq(pageable)))
                .willReturn(new SliceImpl<>(List.of(channel), pageable, false));

        // when
        PageResponse<ChannelDto> response = channelService.findAllByUserId(request, pageable);

        // then
        assertThat(response.content()).extracting(ChannelDto::id).containsExactly(channel.getId());
        assertThat(response.hasNext()).isFalse();
    }

    @Test
    @DisplayName("조회 가능한 채널이 없으면 빈 목록을 반환한다")
    void findAllByUserId_fail_emptyList() {
        // given
        UUID userId = UUID.randomUUID();
        FindAllChannelsRequest request = new FindAllChannelsRequest(userId, null);
        Pageable pageable = PageRequest.of(0, 10);

        given(channelRepository.findAllByUserIdWithCursor(eq(userId), any(Instant.class), eq(pageable)))
                .willReturn(new SliceImpl<>(List.of(), pageable, false));

        // when
        PageResponse<ChannelDto> response = channelService.findAllByUserId(request, pageable);

        // then
        then(readStatusRepository).shouldHaveNoInteractions();
        then(messageRepository).shouldHaveNoInteractions();
        assertThat(response.content()).isEmpty();
        assertThat(response.hasNext()).isFalse();
    }
}
