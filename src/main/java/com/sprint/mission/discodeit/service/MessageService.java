package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface MessageService {
    Message create(MessageDto.Request request, List<BinaryContentDto.Request> attachments);
    Message find(UUID messageId);
    List<Message> findAllByChannelId(UUID channelId);
    Message update(UUID messageId, MessageDto.Request request);
    Slice<Message> findMessagesByCursor(UUID channelId, Instant cursor, Pageable pageable);
    void delete(UUID messageId);
}
