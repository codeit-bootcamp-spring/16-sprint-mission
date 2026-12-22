package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.common.PageResponse;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.message.MessageDto;

import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface MessageService {

    MessageDto createMessage(
            MessageCreateRequest dto,
            List<MultipartFile> attachments
    ) throws IOException;

    MessageDto findMessage(UUID messageId);

    PageResponse<MessageDto> findAllMessagesByChannelId(
            UUID channelId,
            Instant cursor,
            Pageable pageable
    );

    MessageDto updateMessage(UUID messageId, MessageUpdateRequest dto);

    void deleteMessage(UUID messageId);
}
