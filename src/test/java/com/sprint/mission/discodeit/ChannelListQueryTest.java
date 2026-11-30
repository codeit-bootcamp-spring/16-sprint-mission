package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.basic.BasicChannelService;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.service.basic.BasicMessageService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChannelListQueryTest {

    @Test
    void loadsEachRepositoryOnceAndKeepsPrivacyAndRealLatestTime() {
        var channels = mock(ChannelRepository.class);
        var messages = mock(MessageRepository.class);
        var statuses = mock(ReadStatusRepository.class);
        var binaries = mock(BinaryContentRepository.class);
        var users = mock(UserRepository.class);
        var service = new BasicChannelService(channels, statuses, messages, users, mock(MessageService.class));
        User user = new User("test", "test@example.com", "password");
        UUID userId = user.getId();
        List<Channel> allChannels = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            allChannels.add(new Channel("public-" + i, "test"));
        }
        Channel joined = new Channel(ChannelType.PRIVATE, null, null);
        Channel hidden = new Channel(ChannelType.PRIVATE, null, null);
        allChannels.add(joined);
        allChannels.add(hidden);
        ReadStatus member = new ReadStatus(user, joined, Instant.now());
        Message first = new Message("first", null, allChannels.get(0));
        Message second = new Message("second", null, allChannels.get(0));
        Message unrelated = new Message("hidden", null, hidden);
        when(channels.findAll()).thenReturn(allChannels);
        when(statuses.findAll()).thenReturn(List.of(member));
        when(messages.findAll()).thenReturn(List.of(first, second, unrelated));

        service.initializeLastMessageTimes();
        clearInvocations(channels, statuses, messages);
        var result = service.findAllByUserId(userId);

        assertEquals(51, result.size());
        assertFalse(result.stream().anyMatch(channel -> channel.id().equals(hidden.getId())));
        Instant latest = first.getCreatedAt().isAfter(second.getCreatedAt())
                ? first.getCreatedAt() : second.getCreatedAt();
        assertEquals(latest, result.get(0).lastMessageAt());
        assertNull(result.get(1).lastMessageAt());
        assertEquals(List.of(userId), result.get(50).participantUserIds());
        assertTrue(result.get(0).participantUserIds().isEmpty());
        verify(channels, times(1)).findAll();
        verify(statuses, times(1)).findAll();
        verifyNoInteractions(messages);
    }

    @Test
    void emptyChannelListDoesNotLoadMessages() {
        var channels = mock(ChannelRepository.class);
        var messages = mock(MessageRepository.class);
        var statuses = mock(ReadStatusRepository.class);
        when(channels.findAll()).thenReturn(List.of());
        when(statuses.findAll()).thenReturn(List.of());
        var service = new BasicChannelService(channels, statuses, messages,
                mock(UserRepository.class), mock(MessageService.class));

        assertTrue(service.findAllByUserId(UUID.randomUUID()).isEmpty());
        verifyNoInteractions(messages);
    }

    @Test
    void messageDeletionStillRemovesEveryAttachment() {
        var messages = mock(MessageRepository.class);
        var binaries = mock(BinaryContentRepository.class);
        var firstFile = new BinaryContent("first.txt", "text/plain", new byte[0]);
        var secondFile = new BinaryContent("second.txt", "text/plain", new byte[0]);
        Message message = new Message("test", null, new Channel("other", "test"),
                List.of(firstFile, secondFile));
        when(messages.findById(message.getId())).thenReturn(Optional.of(message));
        when(messages.deleteById(message.getId())).thenReturn(true);
        var service = new BasicMessageService(messages, mock(UserRepository.class),
                mock(ChannelRepository.class), binaries, mock(ReadStatusRepository.class));

        service.delete(message.getId());

        verify(binaries).deleteById(firstFile.getId());
        verify(binaries).deleteById(secondFile.getId());
    }
}
