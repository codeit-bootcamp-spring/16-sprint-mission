package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class BasicChannelServiceTest {

    @Mock ReadStatusRepository readStatusRepository;
    @Mock UserRepository userRepository;
    @Mock MessageRepository messageRepository;
    @Mock ChannelRepository channelRepository;
    @Mock ChannelMapper channelMapper;

    @InjectMocks BasicChannelService channelService;

    // public_channel_create
    @Test
    @DisplayName("공개 채널 생성 성공")
    void create_success() {
        // given
        PublicChannelCreateRequest request = new PublicChannelCreateRequest("channel1", "channel1 created");
        ChannelDto expected = new ChannelDto(UUID.randomUUID(), ChannelType.PUBLIC, request.name(), request.description(), List.of(), null);
        given(channelMapper.toDto(any(Channel.class))).willReturn(expected);

        // when
        ChannelDto result = channelService.create(request);

        // then
        assertThat(result.type()).isEqualTo(ChannelType.PUBLIC);
        then(channelRepository).should().save(any(Channel.class));

    }

    @Test
    @DisplayName("공개 채널 생성 실패")
    void create_fail() {
        // given
        PublicChannelCreateRequest request = new PublicChannelCreateRequest("channel1", "channel1 created");
        given(channelRepository.save(any(Channel.class))).willThrow(new RuntimeException("DB 오류"));

        // when & then
        assertThatThrownBy(() -> channelService.create(request))
                .isInstanceOf(RuntimeException.class);
        then(channelMapper).should(never()).toDto(any());
    }

    // private_channel_create
    @Test
    @DisplayName("비공개 채널 생성 성공")
    void testCreate_success() {
        // given
        UUID userId1 = UUID.randomUUID();
        UUID userId2 = UUID.randomUUID();
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of(userId1, userId2));
        User user1 = new User("kim", "kim@test.com", "password1234", null);
        User user2 = new User("hong", "hong@test.com", "password2345", null);
        ChannelDto expected = new ChannelDto(UUID.randomUUID(), ChannelType.PRIVATE, null, null, List.of(), null);

        given(userRepository.findAllById(request.participantIds())).willReturn(List.of(user1, user2));
        given(channelMapper.toDto(any(Channel.class))).willReturn(expected);

        // when
        ChannelDto result = channelService.create(request);

        // then
        assertThat(result.type()).isEqualTo(ChannelType.PRIVATE);
        then(channelRepository).should().save(any(Channel.class));
        then(readStatusRepository).should().saveAll(anyList());

    }

    @Test
    @DisplayName("비공개 채널 생성 실패")
    void testCreate_fail() {
        // given
        PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of(UUID.randomUUID()));
        given(channelRepository.save(any(Channel.class))).willThrow(new RuntimeException("DB 오류"));

        // when & then
        assertThatThrownBy(() -> channelService.create(request))
                .isInstanceOf(RuntimeException.class);
        then(readStatusRepository).should(never()).saveAll(anyList());

    }

    // 채널 목록 조회
    @Test
    @DisplayName("채널 목록 조회 성공")
    void findAllByUserId_success() {
        // given
        UUID userId = UUID.randomUUID();
        Channel publicChannel = new Channel(ChannelType.PUBLIC, "channel1", "channel1 created");
        ChannelDto dto = new ChannelDto(UUID.randomUUID(), ChannelType.PUBLIC, publicChannel.getName(), publicChannel.getDescription(), List.of(), null);

        given(readStatusRepository.findAllByUserId(userId)).willReturn(List.of());
        given(channelRepository.findAllByTypeOrIdIn(eq(ChannelType.PUBLIC), anyList()))
                .willReturn(List.of(publicChannel));
        given(channelMapper.toDto(publicChannel)).willReturn(dto);

        // when
        List<ChannelDto> result = channelService.findAllByUserId(userId);

        // then
        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("채널 목록 조회(빈목록)")
    void findAllByUserId_empty() {
        // given
        UUID userId = UUID.randomUUID();
        given(readStatusRepository.findAllByUserId(userId)).willReturn(List.of());
        given(channelRepository.findAllByTypeOrIdIn(eq(ChannelType.PUBLIC), anyList()))
                .willReturn(List.of());

        // when
        List<ChannelDto> result = channelService.findAllByUserId(userId);

        // then
        assertThat(result).isEmpty();

    }

    // update
    @Test
    @DisplayName("채널 수정 성공")
    void update_success() {
        // given
        UUID channelId = UUID.randomUUID();
        Channel channel = new Channel(ChannelType.PUBLIC, "channel1", "channel1 created");
        PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("newChannel1", "newChannel Created");
        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));

        // when
        channelService.update(channelId, request);

        // then
        assertThat(channel.getName()).isEqualTo(request.newName());
    }

    @Test
    @DisplayName("채널 수정 실패(404)")
    void update_fail_not_found() {
        // given
        UUID channelId = UUID.randomUUID();
        given(channelRepository.findById(channelId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> channelService.update(channelId, new PublicChannelUpdateRequest("newChannel", "newChannel created")))
                .isInstanceOf(ChannelNotFoundException.class);
    }

    @Test
    @DisplayName("채널 수정 실패(비공개)")
    void update_fail_private() {
        // given
        UUID channelId = UUID.randomUUID();
        Channel channel = new Channel(ChannelType.PRIVATE, null, null);
        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));

        // when & then
        assertThatThrownBy(() -> channelService.update(channelId, new PublicChannelUpdateRequest("newChannel", "newChannel Created")))
                .isInstanceOf(PrivateChannelUpdateException.class);
    }

    // delete
    @Test
    @DisplayName("채널 삭제 성공")
    void delete_success() {
        // given
        UUID channelId = UUID.randomUUID();
        given(channelRepository.existsById(channelId)).willReturn(true);

        // when
        channelService.delete(channelId);

        // then
        then(messageRepository).should().deleteAllByChannelId(channelId);
        then(readStatusRepository).should().deleteAllByChannelId(channelId);
        then(channelRepository).should().deleteById(channelId);
    }

    @Test
    @DisplayName("채널 삭제 실패")
    void delete_fail() {
        // given
        UUID channelId = UUID.randomUUID();
        given(channelRepository.existsById(channelId)).willReturn(false);

        // when & then
        assertThatThrownBy(() -> channelService.delete(channelId))
                .isInstanceOf(ChannelNotFoundException.class);
        then(channelRepository).should(never()).deleteById(any());
    }
}