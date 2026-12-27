package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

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
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(fixture.getChannel()));
        when(userRepository.findById(authorId)).thenReturn(Optional.of(fixture.getAuthor()));
        MessageDto expected = dto();
        when(messageMapper.toDto(any())).thenReturn(expected);
        // when
        MessageDto result = service.create(new MessageCreateRequest("hello", channelId, authorId), List.of());
        // then
        verify(messageRepository).save(messageCaptor.capture());
        assertThat(messageCaptor.getValue().getContent()).isEqualTo("hello");
        assertThat(messageCaptor.getValue().getChannel()).isSameAs(fixture.getChannel());
        assertThat(messageCaptor.getValue().getAuthor()).isSameAs(fixture.getAuthor());
        assertThat(result).isSameAs(expected);
        verifyNoInteractions(binaryContentStorage);
    }

    @Test
    void createRejectsMissingChannel() {
        when(channelRepository.findById(channelId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(new MessageCreateRequest("hello", channelId, authorId), List.of()))
                .isInstanceOf(ChannelNotFoundException.class);
        verifyNoInteractions(messageRepository);
        verifyNoInteractions(userRepository);
    }

    @Test
    void createRejectsMissingAuthor() {
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(message().getChannel()));
        when(userRepository.findById(authorId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(new MessageCreateRequest("hello", channelId, authorId), List.of()))
                .isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(messageRepository);
        verifyNoInteractions(binaryContentRepository);
    }

    @Test
    void updateChangesContent() {
        Message message = message();
        when(messageRepository.findById(messageId)).thenReturn(Optional.of(message));
        MessageDto expected = dto();
        when(messageMapper.toDto(message)).thenReturn(expected);
        assertThat(service.update(messageId, new MessageUpdateRequest("updated"))).isSameAs(expected);
        assertThat(message.getContent()).isEqualTo("updated");
    }

    @Test
    void updateRejectsMissingMessage() {
        when(messageRepository.findById(messageId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(messageId, new MessageUpdateRequest("updated")))
                .isInstanceOf(MessageNotFoundException.class);
        verifyNoInteractions(messageMapper);
    }

    @Test
    void deleteRemovesExistingMessage() {
        when(messageRepository.existsById(messageId)).thenReturn(true);
        service.delete(messageId);
        verify(messageRepository).deleteById(messageId);
    }

    @Test
    void deleteRejectsMissingMessage() {
        when(messageRepository.existsById(messageId)).thenReturn(false);
        assertThatThrownBy(() -> service.delete(messageId)).isInstanceOf(MessageNotFoundException.class);
        verify(messageRepository, never()).deleteById(any());
    }

    @Test
    void findAllMapsSliceAndUsesLastCreatedAtAsCursor() {
        Instant cursor = Instant.parse("2026-02-01T00:00:00Z");
        Pageable pageable = PageRequest.of(0, 2, Sort.by("createdAt").descending());
        Message message = message();
        MessageDto dto = dto();
        when(messageRepository.findAllByChannelIdWithAuthor(channelId, cursor, pageable))
                .thenReturn(new SliceImpl<>(List.of(message), pageable, true));
        when(messageMapper.toDto(message)).thenReturn(dto);
        PageResponse<MessageDto> expected = new PageResponse<>(List.of(dto), dto.createdAt(), 2, true, null);
        when(pageResponseMapper.<MessageDto>fromSlice(any(), eq(dto.createdAt()))).thenReturn(expected);
        assertThat(service.findAllByChannelId(channelId, cursor, pageable)).isSameAs(expected);
        verify(pageResponseMapper).fromSlice(argThat(slice -> slice.hasNext()
                && slice.getContent().equals(List.of(dto))), eq(dto.createdAt()));
    }

    @Test
    void findAllPropagatesRepositoryFailure() {
        Instant cursor = Instant.now();
        Pageable pageable = PageRequest.of(0, 2);
        RuntimeException failure = new org.springframework.dao.DataAccessResourceFailureException("lookup failed");
        when(messageRepository.findAllByChannelIdWithAuthor(channelId, cursor, pageable)).thenThrow(failure);
        assertThatThrownBy(() -> service.findAllByChannelId(channelId, cursor, pageable)).isSameAs(failure);
        verifyNoInteractions(pageResponseMapper);
    }
}

