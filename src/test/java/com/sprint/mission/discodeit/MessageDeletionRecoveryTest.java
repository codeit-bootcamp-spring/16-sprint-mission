package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.dto.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.MessageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class MessageDeletionRecoveryTest {
    @Autowired MessageRepository messages;
    @Autowired ChannelRepository channels;
    @Autowired BinaryContentRepository files;
    @Autowired BinaryContentService binaries;
    @Autowired MessageService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager;

    @Value("${discodeit.storage.local.root-path}")
    private Path storageRoot;

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    @Transactional
    void attachmentCannotBeLinkedTwice(boolean linkToAnotherMessage) {
        var channel = channels.save(new Channel("messages", "test"));
        var file = files.save(new BinaryContent("attachment.txt", "text/plain", 1));
        var owner = messages.save(new Message("owner", null, channel, List.of(file)));
        var target = linkToAnotherMessage
                ? messages.save(new Message("another message", null, channel))
                : owner;
        messages.flush();

        var exception = assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                "insert into message_attachments (message_id, attachment_id) values (?, ?)",
                target.getId(), file.getId()));
        assertTrue(exception.getMostSpecificCause().getMessage()
                .contains("uq_message_attachments_attachment_id"));
    }

    @Test
    void deletingMessageRemovesOnlyItsOwnAttachmentAfterCommit() {
        var channel = channels.saveAndFlush(new Channel("messages", "test"));
        try {
            var savedMessages = new TransactionTemplate(transactionManager).execute(status -> {
                var firstFile = binaries.create(new BinaryContentCreateRequest(
                        "attachment.txt", "text/plain", new byte[]{1}));
                var secondFile = binaries.create(new BinaryContentCreateRequest(
                        "attachment.txt", "text/plain", new byte[]{1}));
                return List.of(
                        messages.save(new Message("first", null, channel, List.of(firstFile))),
                        messages.save(new Message("second", null, channel, List.of(secondFile))));
            });
            var first = savedMessages.get(0);
            var second = savedMessages.get(1);
            var firstFileId = first.getAttachmentIds().get(0);
            var secondFileId = second.getAttachmentIds().get(0);
            var firstPath = storageRoot.resolve(firstFileId.toString());
            var secondPath = storageRoot.resolve(secondFileId.toString());
            assertTrue(Files.exists(firstPath));
            assertTrue(Files.exists(secondPath));

            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                service.delete(first.getId());
                assertTrue(Files.exists(firstPath));
            });

            assertFalse(messages.existsById(first.getId()));
            assertFalse(files.existsById(firstFileId));
            assertFalse(Files.exists(firstPath));
            assertTrue(messages.existsById(second.getId()));
            assertTrue(files.existsById(secondFileId));
            assertTrue(Files.exists(secondPath));
        } finally {
            service.deleteAllByChannelId(channel.getId());
            channels.deleteById(channel.getId());
        }
    }
}
