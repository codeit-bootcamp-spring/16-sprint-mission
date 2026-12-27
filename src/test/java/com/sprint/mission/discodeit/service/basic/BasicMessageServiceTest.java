package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.request.*;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.*;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

@ExtendWith(MockitoExtension.class)
class BasicMessageServiceTest {
    @Mock MessageRepository messageRepository;
    @Mock ChannelRepository channelRepository;
    @Mock UserRepository userRepository;
    @Mock MessageMapper messageMapper;
    @Mock BinaryContentStorage binaryContentStorage;
    @Mock BinaryContentRepository binaryContentRepository;
    @Mock PageResponseMapper pageResponseMapper;
    @InjectMocks BasicMessageService service;
    @Captor ArgumentCaptor<Message> messageCaptor;
    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private final UUID messageId = UUID.randomUUID();

    private Message message() {
        return new Message("hello", new Channel(ChannelType.PUBLIC, "general", "notice"),
                new User("tester", "tester@test.com", "password", null), List.of());
    }

    private MessageDto dto() {
        return new MessageDto(messageId, Instant.parse("2026-01-01T00:00:00Z"), null,
                "hello", channelId, null, List.of());
    }

    @Test
    void createSavesContentChannelAndAuthor() {
        // given
        Message fixture = message();
        given(channelRepository.findById(channelId)).willReturn(Optional.of(fixture.getChannel()));
        given(userRepository.findById(authorId)).willReturn(Optional.of(fixture.getAuthor()));
        MessageDto expected = dto();
        given(messageMapper.toDto(any())).willReturn(expected);
        // when
        MessageDto result = service.create(new MessageCreateRequest("hello", channelId, authorId), List.of());
        // then
        then(messageRepository).should().save(messageCaptor.capture());
        assertThat(messageCaptor.getValue().getContent()).isEqualTo("hello");
        assertThat(messageCaptor.getValue().getChannel()).isSameAs(fixture.getChannel());
        assertThat(messageCaptor.getValue().getAuthor()).isSameAs(fixture.getAuthor());
        assertThat(result).isSameAs(expected);
        then(binaryContentStorage).shouldHaveNoInteractions();
    }

    @Test
    void createRejectsMissingChannel() {
        given(channelRepository.findById(channelId)).willReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(new MessageCreateRequest("hello", channelId, authorId), List.of()))
                .isInstanceOf(ChannelNotFoundException.class);
        then(messageRepository).shouldHaveNoInteractions();
        then(userRepository).shouldHaveNoInteractions();
    }

    @Test
    void createRejectsMissingAuthor() {
        given(channelRepository.findById(channelId)).willReturn(Optional.of(message().getChannel()));
        given(userRepository.findById(authorId)).willReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(new MessageCreateRequest("hello", channelId, authorId), List.of()))
                .isInstanceOf(UserNotFoundException.class);
        then(messageRepository).shouldHaveNoInteractions();
        then(binaryContentRepository).shouldHaveNoInteractions();
    }

    @Test
    void updateChangesContent() {
        Message message = message();
        given(messageRepository.findById(messageId)).willReturn(Optional.of(message));
        MessageDto expected = dto();
        given(messageMapper.toDto(message)).willReturn(expected);
        assertThat(service.update(messageId, new MessageUpdateRequest("updated"))).isSameAs(expected);
        assertThat(message.getContent()).isEqualTo("updated");
    }

    @Test
    void updateRejectsMissingMessage() {
        given(messageRepository.findById(messageId)).willReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(messageId, new MessageUpdateRequest("updated")))
                .isInstanceOf(MessageNotFoundException.class);
        then(messageMapper).shouldHaveNoInteractions();
    }

    @Test
    void deleteRemovesExistingMessage() {
        given(messageRepository.existsById(messageId)).willReturn(true);
        service.delete(messageId);
        then(messageRepository).should().deleteById(messageId);
    }

    @Test
    void deleteRejectsMissingMessage() {
        given(messageRepository.existsById(messageId)).willReturn(false);
        assertThatThrownBy(() -> service.delete(messageId)).isInstanceOf(MessageNotFoundException.class);
        then(messageRepository).should(never()).deleteById(any());
    }

    @Test
    void findAllMapsSliceAndUsesLastCreatedAtAsCursor() {
        Instant cursor = Instant.parse("2026-02-01T00:00:00Z");
        Pageable pageable = PageRequest.of(0, 2, Sort.by("createdAt").descending());
        Message message = message();
        MessageDto dto = dto();
        given(messageRepository.findAllByChannelIdWithAuthor(channelId, cursor, pageable))
                .willReturn(new SliceImpl<>(List.of(message), pageable, true));
        given(messageMapper.toDto(message)).willReturn(dto);
        PageResponse<MessageDto> expected = new PageResponse<>(List.of(dto), dto.createdAt(), 2, true, null);
        given(pageResponseMapper.<MessageDto>fromSlice(any(), eq(dto.createdAt()))).willReturn(expected);
        assertThat(service.findAllByChannelId(channelId, cursor, pageable)).isSameAs(expected);
        then(pageResponseMapper).should().fromSlice(argThat(slice -> slice.hasNext()
                && slice.getContent().equals(List.of(dto))), eq(dto.createdAt()));
    }

    @Test
    void findAllPropagatesRepositoryFailure() {
        Instant cursor = Instant.now();
        Pageable pageable = PageRequest.of(0, 2);
        RuntimeException failure = new org.springframework.dao.DataAccessResourceFailureException("lookup failed");
        given(messageRepository.findAllByChannelIdWithAuthor(channelId, cursor, pageable)).willThrow(failure);
        assertThatThrownBy(() -> service.findAllByChannelId(channelId, cursor, pageable)).isSameAs(failure);
        then(pageResponseMapper).shouldHaveNoInteractions();
    }
}

