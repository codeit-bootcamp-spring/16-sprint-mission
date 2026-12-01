package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.service.MessageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class MessageDeletionRecoveryTest {
    @Autowired MessageRepository messages;
    @Autowired ChannelRepository channels;
    @Autowired BinaryContentRepository files;
    @Autowired MessageService service;

    @Test
    void deletingMessagesPreservesSharedAttachmentUntilLastReferenceDisappears() {
        var channel = channels.save(new Channel("messages", "test"));
        var file = files.save(new BinaryContent("shared.txt", "text/plain", new byte[]{1}));
        var first = messages.save(new Message("first", null, channel, List.of(file)));
        var second = messages.saveAndFlush(new Message("second", null, channel, List.of(file)));

        service.delete(first.getId());
        assertFalse(messages.existsById(first.getId()));
        assertTrue(files.existsById(file.getId()));

        service.delete(second.getId());
        assertFalse(messages.existsById(second.getId()));
        assertFalse(files.existsById(file.getId()));
    }
}
