package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.repository.file.*;
import com.sprint.mission.discodeit.repository.jcf.*;
import com.sprint.mission.discodeit.service.basic.BasicChannelService;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.service.basic.BasicMessageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChannelLastMessageTest {

    @TempDir
    Path directory;

    private final User user = new User("test", "test@example.com", "password");

    private BasicMessageService messageService(MessageRepository messages, ChannelRepository channels,
                                               BinaryContentRepository binaries) {
        UserRepository users = mock(UserRepository.class);
        when(users.findById(user.getId())).thenReturn(Optional.of(user));
        return new BasicMessageService(messages, users, channels, binaries, mock(ReadStatusRepository.class));
    }

    private BasicChannelService channelService(ChannelRepository channels, MessageRepository messages) {
        return new BasicChannelService(channels, mock(ReadStatusRepository.class), messages,
                mock(UserRepository.class), mock(MessageService.class));
    }

    @Test
    void latestTimestampTracksCreatesDeletesAndEmptyChannelInJcf() {
        verifyLifecycle(new JCFChannelRepository(), new JCFMessageRepository());
    }

    @Test
    void latestTimestampSurvivesFileRepositoryReload() {
        var channels = new FileChannelRepository(directory.resolve("channels"));
        var messages = new FileMessageRepository(directory.resolve("messages"));
        verifyLifecycle(channels, messages);
        var reloaded = new FileChannelRepository(directory.resolve("channels"));
        assertNull(reloaded.findAll().get(0).getLastMessageAt());
    }

    private void verifyLifecycle(ChannelRepository channels, MessageRepository messages) {
        Channel channel = new Channel("test", "test");
        channels.save(channel);
        var service = messageService(messages, channels, new JCFBinaryContentRepository());
        var first = service.create(new MessageCreateRequest("one", channel.getId(), user.getId(), List.of()));
        assertEquals(first.createdAt(), channels.findById(channel.getId()).orElseThrow().getLastMessageAt());
        var second = service.create(new MessageCreateRequest("two", channel.getId(), user.getId(), List.of()));
        assertEquals(second.createdAt(), channels.findById(channel.getId()).orElseThrow().getLastMessageAt());
        service.delete(second.id());
        assertEquals(first.createdAt(), channels.findById(channel.getId()).orElseThrow().getLastMessageAt());
        service.delete(first.id());
        assertNull(channels.findById(channel.getId()).orElseThrow().getLastMessageAt());
    }

    @Test
    void startupRepairsExistingChannelAndPreservesUnrelatedTimestamps() {
        var channels = new FileChannelRepository(directory.resolve("channels"));
        var messages = new FileMessageRepository(directory.resolve("messages"));
        Channel channel = new Channel("existing", "existing");
        Channel empty = new Channel("empty", "empty");
        empty.updateLastMessageAt(Instant.now());
        channels.save(channel);
        channels.save(empty);
        Message message = new Message("existing message", user.getId(), channel.getId());
        messages.save(message);

        var service = channelService(channels, messages);
        service.initializeLastMessageTimes();
        service.initializeLastMessageTimes();

        Channel restored = channels.findById(channel.getId()).orElseThrow();
        assertEquals(message.getCreatedAt(), restored.getLastMessageAt());
        assertEquals(channel.getCreatedAt(), restored.getCreatedAt());
        assertEquals(channel.getUpdatedAt(), restored.getUpdatedAt());
        assertNull(channels.findById(empty.getId()).orElseThrow().getLastMessageAt());
    }

    @Test
    void failedChannelUpdateRollsBackCreatedMessageAndAttachments() {
        var channels = spy(new JCFChannelRepository());
        var messages = new JCFMessageRepository();
        var binaries = new JCFBinaryContentRepository();
        Channel channel = new Channel("test", "test");
        channels.save(channel);
        doThrow(new IllegalStateException("save failed")).doCallRealMethod().when(channels).save(any());
        var service = messageService(messages, channels, binaries);

        assertThrows(IllegalStateException.class, () -> service.create(new MessageCreateRequest(
                "failed", channel.getId(), user.getId(),
                List.of(new BinaryContentCreateRequest("a.png", "image/png", new byte[]{1})))));
        assertTrue(messages.findAll().isEmpty());
        assertTrue(binaries.findAll().isEmpty());
        assertNull(channel.getLastMessageAt());
    }

    @Test
    void failedMessageDeletionPreservesPendingCleanup() {
        var channels = new JCFChannelRepository();
        var messages = spy(new JCFMessageRepository());
        Channel channel = new Channel("test", "test");
        channels.save(channel);
        var service = messageService(messages, channels, new JCFBinaryContentRepository());
        var created = service.create(new MessageCreateRequest("test", channel.getId(), user.getId(), List.of()));
        doThrow(new IllegalStateException("delete failed")).when(messages).deleteById(created.id());

        assertThrows(IllegalStateException.class, () -> service.delete(created.id()));
        assertTrue(messages.existsById(created.id()));
        assertTrue(messages.findById(created.id()).orElseThrow().isDeletionPending());
        assertNull(channel.getLastMessageAt());
    }

    @Test
    void concurrentCreatesKeepTheMaximumTimestamp() throws Exception {
        var channels = new JCFChannelRepository();
        var messages = new JCFMessageRepository();
        Channel channel = new Channel("test", "test");
        channels.save(channel);
        var service = messageService(messages, channels, new JCFBinaryContentRepository());
        var executor = Executors.newFixedThreadPool(4);
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                tasks.add(() -> {
                    service.create(new MessageCreateRequest("concurrent", channel.getId(), user.getId(), List.of()));
                    return null;
                });
            }
            for (var result : executor.invokeAll(tasks)) {
                result.get();
            }
        } finally {
            executor.shutdownNow();
        }
        assertEquals(20, messages.findAll().size());
        Instant latest = messages.findAll().stream().map(Message::getCreatedAt).max(Instant::compareTo).orElseThrow();
        assertEquals(latest, channel.getLastMessageAt());
    }
}
