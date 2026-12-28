package com.sprint.mission.discodeit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.Mockito.mock;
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
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.sprint.mission.discodeit.service.basic.BasicChannelService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BasicChannelServiceTest {

    @Mock private ChannelRepository channelRepository;
    @Mock private ReadStatusRepository readStatusRepository;
    @Mock private MessageRepository messageRepository;
    @Mock private UserRepository userRepository;
    @Mock private ChannelMapper channelMapper;

    @InjectMocks private BasicChannelService channelService;

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("PUBLIC 채널 생성 성공 시 DTO를 반환한다")
        void createPublic_success() {
            // given
            PublicChannelCreateRequest request = new PublicChannelCreateRequest("general", "공지 채널");
            ChannelDto expected = mock(ChannelDto.class);

            given(channelRepository.save(any(Channel.class))).willAnswer(invocation -> invocation.getArgument(0));
            given(channelMapper.toDto(any(Channel.class))).willReturn(expected);

            // when
            ChannelDto result = channelService.create(request);

            // then
            assertThat(result).isSameAs(expected);
            then(channelRepository).should().save(any(Channel.class));
            then(readStatusRepository).should(never()).saveAll(any());
        }

        @Test
        @DisplayName("PUBLIC 채널 저장 실패 시 예외를 전파한다")
        void createPublic_saveFailure_throwsException() {
            // given
            PublicChannelCreateRequest request = new PublicChannelCreateRequest("general", "공지 채널");
            given(channelRepository.save(any(Channel.class))).willThrow(new RuntimeException("DB 오류"));

            // when & then
            assertThatThrownBy(() -> channelService.create(request))
                    .isInstanceOf(RuntimeException.class);
        }

        @Test
        @DisplayName("PRIVATE 채널 생성 성공 시 참여자 ReadStatus를 저장하고 DTO를 반환한다")
        void createPrivate_success() {
            // given
            UUID userId = UUID.randomUUID();
            PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of(userId));
            User user = mock(User.class);
            ChannelDto expected = mock(ChannelDto.class);

            given(channelRepository.save(any(Channel.class))).willAnswer(invocation -> invocation.getArgument(0));
            given(userRepository.findAllById(request.participantIds())).willReturn(List.of(user));
            given(channelMapper.toDto(any(Channel.class))).willReturn(expected);

            // when
            ChannelDto result = channelService.create(request);

            // then
            assertThat(result).isSameAs(expected);
            then(userRepository).should().findAllById(request.participantIds());
            then(readStatusRepository).should().saveAll(any());
        }

        @Test
        @DisplayName("PRIVATE 채널 생성 시 채널 저장 실패하면 예외를 전파한다")
        void createPrivate_saveFailure_throwsException() {
            // given
            PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(List.of(UUID.randomUUID()));
            given(channelRepository.save(any(Channel.class))).willThrow(new RuntimeException("DB 오류"));

            // when & then
            assertThatThrownBy(() -> channelService.create(request))
                    .isInstanceOf(RuntimeException.class);
            then(readStatusRepository).should(never()).saveAll(any());
        }
    }

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        @DisplayName("PUBLIC 채널 수정 성공 시 DTO를 반환한다")
        void update_public_success() {
            // given
            UUID channelId = UUID.randomUUID();
            PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("새이름", "새설명");
            Channel channel = mock(Channel.class);
            ChannelDto expected = mock(ChannelDto.class);

            given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
            given(channel.getType()).willReturn(ChannelType.PUBLIC);
            given(channel.getId()).willReturn(channelId);
            given(channel.getName()).willReturn("새이름");
            given(channelMapper.toDto(channel)).willReturn(expected);

            // when
            ChannelDto result = channelService.update(channelId, request);

            // then
            assertThat(result).isSameAs(expected);
            then(channel).should().update("새이름", "새설명");
        }

        @Test
        @DisplayName("PRIVATE 채널 수정 시도 시 PrivateChannelUpdateException을 던진다")
        void update_private_throwsException() {
            // given
            UUID channelId = UUID.randomUUID();
            PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("새이름", "새설명");
            Channel channel = mock(Channel.class);

            given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
            given(channel.getType()).willReturn(ChannelType.PRIVATE);

            // when & then
            assertThatThrownBy(() -> channelService.update(channelId, request))
                    .isInstanceOf(PrivateChannelUpdateException.class);
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        @DisplayName("존재하는 채널이면 연관 데이터와 함께 삭제한다")
        void delete_success() {
            // given
            UUID channelId = UUID.randomUUID();
            given(channelRepository.existsById(channelId)).willReturn(true);
            willDoNothing().given(messageRepository).deleteAllByChannelId(channelId);
            willDoNothing().given(readStatusRepository).deleteAllByChannelId(channelId);
            willDoNothing().given(channelRepository).deleteById(channelId);

            // when
            channelService.delete(channelId);

            // then
            then(messageRepository).should().deleteAllByChannelId(channelId);
            then(readStatusRepository).should().deleteAllByChannelId(channelId);
            then(channelRepository).should().deleteById(channelId);
        }

        @Test
        @DisplayName("존재하지 않는 채널이면 ChannelNotFoundException을 던진다")
        void delete_notFound_throwsException() {
            // given
            UUID channelId = UUID.randomUUID();
            given(channelRepository.existsById(channelId)).willReturn(false);

            // when & then
            assertThatThrownBy(() -> channelService.delete(channelId))
                    .isInstanceOf(ChannelNotFoundException.class);
            then(channelRepository).should(never()).deleteById(any());
        }
    }

    @Nested
    @DisplayName("findAllByUserId")
    class FindAllByUserId {

        @Test
        @DisplayName("구독 채널 ID를 조회한 뒤 공개/참여 채널 목록을 DTO로 반환한다")
        void findAllByUserId_success() {
            // given
            UUID userId = UUID.randomUUID();
            UUID subscribedChannelId = UUID.randomUUID();
            ReadStatus readStatus = mock(ReadStatus.class);
            Channel subscribedChannel = mock(Channel.class);
            Channel publicChannel = mock(Channel.class);
            ChannelDto dto = mock(ChannelDto.class);

            given(subscribedChannel.getId()).willReturn(subscribedChannelId);
            given(readStatus.getChannel()).willReturn(subscribedChannel);
            given(readStatusRepository.findAllByUserId(userId)).willReturn(List.of(readStatus));
            given(channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of(subscribedChannelId)))
                    .willReturn(List.of(publicChannel));
            given(channelMapper.toDto(publicChannel)).willReturn(dto);

            // when
            List<ChannelDto> result = channelService.findAllByUserId(userId);

            // then
            assertThat(result).containsExactly(dto);
        }

        @Test
        @DisplayName("조회된 채널이 없으면 빈 리스트를 반환한다")
        void findAllByUserId_empty() {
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
    }
}