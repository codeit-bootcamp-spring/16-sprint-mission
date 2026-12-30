package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

import java.awt.print.Pageable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class BasicMessageServiceTest {

    @Mock MessageRepository messageRepository;
    @Mock ChannelRepository channelRepository;
    @Mock UserRepository userRepository;
    @Mock MessageMapper messageMapper;
    @Mock BinaryContentRepository binaryContentRepository;
    @Mock BinaryContentStorage binaryContentStorage;
    @Mock PageResponseMapper pageResponseMapper;

    @InjectMocks BasicMessageService messageService;

    // create
    @Test
    @DisplayName("메시지 생성 성공")
    void create_success() {
        // given
        UUID channelId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        MessageCreateRequest request = new MessageCreateRequest("안녕하세요", channelId, authorId);
        Channel channel = new Channel(ChannelType.PUBLIC, "공지", "공지 채널");
        User author = new User("kim", "kim@test.com", "password123", null);
        MessageDto expected = new MessageDto(UUID.randomUUID(), null, null, "안녕하세요", channelId, null, List.of());

        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
        given(userRepository.findById(authorId)).willReturn(Optional.of(author));
        given(messageMapper.toDto(any(Message.class))).willReturn(expected);

        // when
        MessageDto result = messageService.create(request, List.of());

        // then
        assertThat(result.content()).isEqualTo("안녕하세요");
        then(messageRepository).should().save(any(Message.class));
    }

    @Test
    @DisplayName("메시지 생성 실패(404)")
    void create_fail() {
        // given
        UUID channelId = UUID.randomUUID();
        MessageCreateRequest request = new MessageCreateRequest("안녕하세요", channelId, null);
        given(channelRepository.findById(channelId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> messageService.create(request, List.of()))
                .isInstanceOf(ChannelNotFoundException.class);
        then(messageRepository).should(never()).save(any());
    }

    // update
    @Test
    @DisplayName("메시지 수정 성공")
    void update_success() {
        // given
        UUID messageId = UUID.randomUUID();
        Channel channel = new Channel(ChannelType.PUBLIC, "공지", "공지 채널");
        User user = new User("hong", "hong@test.com", "password1234", null);
        Message message = new Message("내용", channel, user, List.of());
        given(messageRepository.findById(messageId)).willReturn(Optional.of(message));

        // when
        messageService.update(messageId, new MessageUpdateRequest("수정된 내용"));

        // then
        assertThat(message.getContent()).isEqualTo("수정된 내용");

    }

    @Test
    @DisplayName("메시지 수정 실패(404)")
    void update_fail() {
        // given
        UUID messageId = UUID.randomUUID();
        given(messageRepository.findById(messageId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> messageService.update(messageId, new MessageUpdateRequest("수정된 내용")))
                .isInstanceOf(MessageNotFoundException.class);
    }

    // delete
    @Test
    @DisplayName("메시지 삭제 성공")
    void delete_success() {
        // given
        UUID messageId = UUID.randomUUID();
        given(messageRepository.existsById(messageId)).willReturn(true);

        // when
        messageService.delete(messageId);

        // then
        then(messageRepository).should().deleteById(messageId);

    }

    @Test
    @DisplayName("메시지 삭제 실패")
    void delete_fail() {
        // given
        UUID messageId = UUID.randomUUID();
        given(messageRepository.existsById(messageId)).willReturn(false);

        // when & then
        assertThatThrownBy(() -> messageService.delete(messageId))
                .isInstanceOf(MessageNotFoundException.class);
        then(messageRepository).should(never()).deleteById(any());

    }
}