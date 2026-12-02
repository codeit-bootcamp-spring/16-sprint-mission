package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapperImpl;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.basic.BasicMessageService;
import com.sprint.mission.discodeit.service.basic.UserDtoReader;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;

class ChannelDeletionBatchTest {
    @Test
    void readsOnlyTargetMessagesAndCleansDistinctAttachmentsAfterDeletingThem() {
        var messages = mock(MessageRepository.class);
        var channels = mock(ChannelRepository.class);
        var binaries = mock(BinaryContentRepository.class);
        var binaryContentService = mock(BinaryContentService.class);
        var service = new BasicMessageService(messages, mock(UserRepository.class), channels,
                binaries, mock(ReadStatusRepository.class), mock(UserDtoReader.class), mock(BinaryContentMapper.class), mock(MessageMapper.class), new PageResponseMapperImpl(), binaryContentService);
        var channel = new Channel("channel", "test");
        var first = new Message("first", null, channel);
        var second = new Message("second", null, channel);
        UUID fileId = UUID.randomUUID();
        var attachment = mock(MessageRepository.AttachmentId.class);
        when(attachment.getAttachmentId()).thenReturn(fileId);
        var batch = List.of(first, second);
        when(channels.existsById(channel.getId())).thenReturn(true);
        when(messages.findAllByChannel_IdOrderByCreatedAtAsc(channel.getId())).thenReturn(batch);
        when(messages.findAttachmentIds(List.of(first.getId(), second.getId())))
                .thenReturn(List.of(attachment, attachment));

        service.deleteAllByChannelId(channel.getId());

        verify(messages).findAllByChannel_IdOrderByCreatedAtAsc(channel.getId());
        verify(messages, never()).findAll();
        var order = inOrder(messages, binaryContentService);
        order.verify(messages).deleteAll(batch);
        order.verify(binaryContentService).deleteUnreferencedByIds(List.of(fileId));
    }
}
