package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.repository.file.FileMessageRepository;
import com.sprint.mission.discodeit.repository.jcf.*;
import com.sprint.mission.discodeit.service.basic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChannelDeletionBatchTest {
    @TempDir Path directory;

    @Test
    void jcfChannelDeletionScansMessagesOnlyOnce() {
        verifyBatchDeletion(new JCFMessageRepository());
    }

    @Test
    void fileChannelDeletionScansMessagesOnlyOnce() {
        verifyBatchDeletion(new FileMessageRepository(directory));
    }

    private void verifyBatchDeletion(MessageRepository repository) {
        var messages = newestFirst(repository);
        var channels = new JCFChannelRepository();
        var files = new JCFBinaryContentRepository();
        var channel = new Channel("test", "test");
        channels.save(channel);
        List<UUID> messageIds = new ArrayList<>();
        List<UUID> fileIds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            var file = new BinaryContent("test.png", "image/png", new byte[]{1});
            files.save(file);
            var message = new Message("test", UUID.randomUUID(), channel.getId(), List.of(file.getId()));
            messages.save(message);
            channel.updateLastMessageAt(message.getCreatedAt());
            messageIds.add(message.getId());
            fileIds.add(file.getId());
        }
        var unrelated = new Message("other channel", UUID.randomUUID(), UUID.randomUUID());
        messages.save(unrelated);
        var service = channelService(messages, channels, files);
        clearInvocations(messages);

        service.delete(channel.getId());

        verify(messages, times(1)).findAll();
        assertFalse(channels.existsById(channel.getId()));
        messageIds.forEach(id -> assertFalse(messages.existsById(id)));
        fileIds.forEach(id -> assertFalse(files.existsById(id)));
        assertTrue(messages.existsById(unrelated.getId()));
    }

    @Test
    void partialCleanupFailureKeepsCorrectLatestTimeAndRetryInformation() throws Exception {
        var messages = newestFirst(new JCFMessageRepository());
        var channels = new JCFChannelRepository();
        var files = mock(BinaryContentRepository.class);
        var channel = new Channel("test", "test");
        channels.save(channel);
        var first = new Message("older", UUID.randomUUID(), channel.getId());
        var file = UUID.randomUUID();
        var second = new Message("newer", UUID.randomUUID(), channel.getId(), List.of(file));
        var createdAt = BaseEntity.class.getDeclaredField("createdAt");
        createdAt.setAccessible(true);
        createdAt.set(first, Instant.parse("2026-11-29T00:00:00Z"));
        createdAt.set(second, Instant.parse("2026-11-29T00:00:01Z"));
        messages.save(first);
        messages.save(second);
        channel.updateLastMessageAt(second.getCreatedAt());
        when(files.deleteById(file)).thenThrow(new IllegalStateException("disk failed")).thenReturn(true);
        var service = channelService(messages, channels, files);
        clearInvocations(messages);

        assertThrows(IllegalStateException.class, () -> service.delete(channel.getId()));
        assertTrue(channels.existsById(channel.getId()));
        assertEquals(first.getCreatedAt(), channel.getLastMessageAt());
        assertTrue(messages.findById(second.getId()).orElseThrow().isDeletionPending());
        assertFalse(messages.findById(first.getId()).orElseThrow().isDeletionPending());
        verify(messages, times(1)).findAll();

        service.delete(channel.getId());
        verify(messages, times(2)).findAll();
        assertFalse(channels.existsById(channel.getId()));
        assertFalse(messages.existsById(first.getId()));
        assertFalse(messages.existsById(second.getId()));
        verify(files, times(2)).deleteById(file);
    }

    @Test
    void identicalTimestampsStillNeedOnlyOneScan() throws Exception {
        var messages = spy(new JCFMessageRepository());
        var channels = new JCFChannelRepository();
        var files = new JCFBinaryContentRepository();
        var channel = new Channel("test", "test");
        channels.save(channel);
        Instant timestamp = Instant.parse("2026-11-29T00:00:00Z");
        var createdAt = BaseEntity.class.getDeclaredField("createdAt");
        createdAt.setAccessible(true);
        for (int i = 0; i < 10; i++) {
            var message = new Message("same timestamp", UUID.randomUUID(), channel.getId());
            createdAt.set(message, timestamp);
            messages.save(message);
        }
        channel.updateLastMessageAt(timestamp);
        clearInvocations(messages);

        channelService(messages, channels, files).delete(channel.getId());

        verify(messages, times(1)).findAll();
        assertFalse(channels.existsById(channel.getId()));
    }

    private MessageRepository newestFirst(MessageRepository repository) {
        var messages = spy(repository);
        doAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            var result = new ArrayList<Message>((List<Message>) invocation.callRealMethod());
            result.sort(Comparator.comparing(Message::getCreatedAt).reversed());
            return result;
        }).when(messages).findAll();
        return messages;
    }

    private BasicChannelService channelService(MessageRepository messages, ChannelRepository channels,
                                                BinaryContentRepository files) {
        var users = mock(UserRepository.class);
        var statuses = mock(ReadStatusRepository.class);
        return new BasicChannelService(channels, statuses, messages, users,
                new BasicMessageService(messages, users, channels, files, statuses));
    }
}
