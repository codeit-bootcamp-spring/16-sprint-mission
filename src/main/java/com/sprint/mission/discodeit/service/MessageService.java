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
    MessageDto.Response create(MessageDto.CreateRequest request, List<BinaryContentDto.Request> attachments);
    Message find(UUID messageId);
    MessageDto.Response update(UUID messageId, MessageDto.UpdateRequest request);
    Slice<MessageDto.Response> findMessagesByCursor(UUID channelId, Instant cursor, Pageable pageable);
    void delete(UUID messageId);
}
