package com.sprint.mission.discodeit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.basic.BasicMessageService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
class BasicMessageServiceTest {

    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ChannelRepository channelRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private MessageMapper messageMapper;
    @Mock
    private BinaryContentStorage binaryContentStorage;
    @Mock
    private BinaryContentRepository binaryContentRepository;
    @Mock
    private PageResponseMapper pageResponseMapper;

    @InjectMocks
    private BasicMessageService messageService;

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("채널과 작성자가 존재하면 메시지를 저장하고 DTO를 반환한다")
        void create_success() {
            // given
            UUID channelId = UUID.randomUUID();
            UUID authorId = UUID.randomUUID();
            MessageCreateRequest request = new MessageCreateRequest("안녕하세요", channelId, authorId);
            Channel channel = mock(Channel.class);
            User author = mock(User.class);
            MessageDto expected = mock(MessageDto.class);

            given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
            given(userRepository.findById(authorId)).willReturn(Optional.of(author));
            given(messageRepository.save(any(Message.class))).willAnswer(invocation -> invocation.getArgument(0));
            given(messageMapper.toDto(any(Message.class))).willReturn(expected);

            // when
            MessageDto result = messageService.create(request, List.of());

            // then
            assertThat(result).isSameAs(expected);
            then(messageRepository).should().save(any(Message.class));
        }

        @Test
        @DisplayName("작성자가 없으면 UserNotFoundException을 던진다")
        void create_authorNotFound_throwsException() {
            // given
            UUID channelId = UUID.randomUUID();
            UUID authorId = UUID.randomUUID();
            MessageCreateRequest request = new MessageCreateRequest("안녕", channelId, authorId);
            Channel channel = mock(Channel.class);

            given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
            given(userRepository.findById(authorId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> messageService.create(request, List.of()))
                    .isInstanceOf(UserNotFoundException.class);
            then(messageRepository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        @DisplayName("메시지가 존재하면 내용을 수정하고 DTO를 반환한다")
        void update_success() {
            // given
            UUID messageId = UUID.randomUUID();
            MessageUpdateRequest request = new MessageUpdateRequest("수정된 내용");
            Message message = mock(Message.class);
            MessageDto expected = mock(MessageDto.class);

            given(messageRepository.findById(messageId)).willReturn(Optional.of(message));
            given(message.getId()).willReturn(messageId);
            given(messageMapper.toDto(message)).willReturn(expected);

            // when
            MessageDto result = messageService.update(messageId, request);

            // then
            assertThat(result).isSameAs(expected);
            then(message).should().update("수정된 내용");
        }

        @Test
        @DisplayName("메시지가 없으면 MessageNotFoundException을 던진다")
        void update_notFound_throwsException() {
            // given
            UUID messageId = UUID.randomUUID();
            MessageUpdateRequest request = new MessageUpdateRequest("수정된 내용");
            given(messageRepository.findById(messageId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> messageService.update(messageId, request))
                    .isInstanceOf(MessageNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        @DisplayName("메시지가 존재하면 삭제한다")
        void delete_success() {
            // given
            UUID messageId = UUID.randomUUID();
            given(messageRepository.existsById(messageId)).willReturn(true);
            willDoNothing().given(messageRepository).deleteById(messageId);

            // when
            messageService.delete(messageId);

            // then
            then(messageRepository).should().deleteById(messageId);
        }

        @Test
        @DisplayName("메시지가 없으면 MessageNotFoundException을 던진다")
        void delete_notFound_throwsException() {
            // given
            UUID messageId = UUID.randomUUID();
            given(messageRepository.existsById(messageId)).willReturn(false);

            // when & then
            assertThatThrownBy(() -> messageService.delete(messageId))
                    .isInstanceOf(MessageNotFoundException.class);
            then(messageRepository).should(never()).deleteById(any());
        }
    }

    @Nested
    @DisplayName("findAllByChannelId")
    class FindAllByChannelId {

        @Test
        @DisplayName("채널의 메시지 슬라이스를 조회해 PageResponse로 반환한다")
        void findAllByChannelId_success() {
            // given
            UUID channelId = UUID.randomUUID();
            Instant cursor = Instant.now();
            Pageable pageable = PageRequest.of(0, 50);
            Message message = mock(Message.class);
            MessageDto dto = mock(MessageDto.class);
            Slice<Message> slice = new SliceImpl<>(List.of(message), pageable, false);
            PageResponse<MessageDto> expected = new PageResponse<>(List.of(dto), cursor, 50, false, null);

            given(dto.createdAt()).willReturn(cursor);
            given(messageRepository.findAllByChannelIdWithAuthor(eq(channelId), eq(cursor), eq(pageable)))
                    .willReturn(slice);
            given(messageMapper.toDto(message)).willReturn(dto);
            given(pageResponseMapper.<MessageDto>fromSlice(any(), eq(cursor))).willReturn(expected);

            // when
            PageResponse<MessageDto> result = messageService.findAllByChannelId(channelId, cursor, pageable);

            // then
            assertThat(result).isSameAs(expected);
        }

        @Test
        @DisplayName("메시지가 없으면 nextCursor가 null인 빈 PageResponse를 반환한다")
        void findAllByChannelId_empty() {
            // given
            UUID channelId = UUID.randomUUID();
            Pageable pageable = PageRequest.of(0, 50);
            Slice<Message> emptySlice = new SliceImpl<>(List.of(), pageable, false);
            PageResponse<MessageDto> expected = new PageResponse<>(List.of(), null, 50, false, null);

            given(messageRepository.findAllByChannelIdWithAuthor(eq(channelId), any(Instant.class), eq(pageable)))
                    .willReturn(emptySlice);
            given(pageResponseMapper.<MessageDto>fromSlice(any(), eq(null))).willReturn(expected);

            // when
            PageResponse<MessageDto> result = messageService.findAllByChannelId(channelId, null, pageable);

            // then
            assertThat(result.content()).isEmpty();
            assertThat(result.nextCursor()).isNull();
        }
    }
}
