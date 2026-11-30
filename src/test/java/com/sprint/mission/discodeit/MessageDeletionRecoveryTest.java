package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.repository.file.FileMessageRepository;
import com.sprint.mission.discodeit.repository.jcf.JCFChannelRepository;
import com.sprint.mission.discodeit.repository.jcf.JCFMessageRepository;
import com.sprint.mission.discodeit.service.basic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MessageDeletionRecoveryTest {
    @TempDir Path directory;

    @Test
    void attachmentFailureKeepsHiddenMessageAndRetryInformation() {
        var messages = new JCFMessageRepository();
        var channels = new JCFChannelRepository();
        var files = mock(BinaryContentRepository.class);
        Channel channel = new Channel("test", "test");
        channels.save(channel);
        var file = new BinaryContent("test.txt", "text/plain", new byte[0]);
        Message message = new Message("test", null, channel, List.of(file));
        messages.save(message);
        channel.updateLastMessageAt(message.getCreatedAt());
        var service = service(messages, channels, files);
        when(files.deleteById(file.getId())).thenThrow(new IllegalStateException("disk failed")).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> service.delete(message.getId()));
        assertTrue(messages.findById(message.getId()).orElseThrow().isDeletionPending());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(message.getId()));
        assertTrue(service.findAllByChannelId(channel.getId()).isEmpty());
        assertNull(channel.getLastMessageAt());

        service.delete(message.getId());
        assertFalse(messages.existsById(message.getId()));
        verify(files, times(2)).deleteById(file.getId());
    }

    @Test
    void restartRetriesPersistedDeletionAndRemainingAttachments() {
        Path path = directory.resolve("messages");
        var messages = new FileMessageRepository(path);
        var channels = new JCFChannelRepository();
        var files = mock(BinaryContentRepository.class);
        var first = new BinaryContent("first.txt", "text/plain", new byte[0]);
        var second = new BinaryContent("second.txt", "text/plain", new byte[0]);
        Message message = new Message("test", null, new Channel("other", "test"), List.of(first, second));
        messages.save(message);
        when(files.deleteById(first.getId())).thenReturn(true, false);
        when(files.deleteById(second.getId())).thenThrow(new IllegalStateException("disk failed")).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service(messages, channels, files).delete(message.getId()));

        var reloaded = new FileMessageRepository(path);
        assertTrue(reloaded.findById(message.getId()).orElseThrow().isDeletionPending());
        service(reloaded, channels, files).retryPendingDeletions();

        assertFalse(reloaded.existsById(message.getId()));
        verify(files, times(2)).deleteById(first.getId());
        verify(files, times(2)).deleteById(second.getId());
    }

    @Test
    void failedMarkerSaveDoesNotDeleteFilesOrHideMessage() {
        var messages = spy(new JCFMessageRepository());
        var channels = new JCFChannelRepository();
        var files = mock(BinaryContentRepository.class);
        Channel channel = new Channel("test", "test");
        channels.save(channel);
        Message message = new Message("test", null, channel, List.of(new BinaryContent("test.txt", "text/plain", new byte[0])));
        messages.save(message);
        channel.updateLastMessageAt(message.getCreatedAt());
        doThrow(new IllegalStateException("save failed")).when(messages).save(message);

        assertThrows(IllegalStateException.class, () -> service(messages, channels, files).delete(message.getId()));
        assertFalse(message.isDeletionPending());
        assertEquals(message.getCreatedAt(), channel.getLastMessageAt());
        verifyNoInteractions(files);
    }

    @Test
    void channelDeletionKeepsChannelUntilAttachmentCleanupSucceeds() {
        var messages = new JCFMessageRepository();
        var channels = new JCFChannelRepository();
        var files = mock(BinaryContentRepository.class);
        var statuses = mock(ReadStatusRepository.class);
        var users = mock(UserRepository.class);
        Channel channel = new Channel("test", "test");
        channels.save(channel);
        var file = new BinaryContent("test.txt", "text/plain", new byte[0]);
        Message message = new Message("test", null, channel, List.of(file));
        messages.save(message);
        when(files.deleteById(file.getId())).thenThrow(new IllegalStateException("disk failed")).thenReturn(true);
        var service = new BasicChannelService(channels, statuses, messages, users, service(messages, channels, files));

        assertThrows(IllegalStateException.class, () -> service.delete(channel.getId()));
        assertTrue(channels.existsById(channel.getId()));
        service.delete(channel.getId());
        assertFalse(channels.existsById(channel.getId()));
        assertFalse(messages.existsById(message.getId()));
    }

    private BasicMessageService service(MessageRepository messages, ChannelRepository channels,
                                        BinaryContentRepository files) {
        return new BasicMessageService(messages, mock(UserRepository.class), channels, files,
                mock(ReadStatusRepository.class));
    }
}
