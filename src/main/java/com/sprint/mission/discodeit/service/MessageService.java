package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.message.MessageDto;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

public interface MessageService {

    MessageDto createMessage(
            MessageCreateRequest dto,
            List<MultipartFile> attachments
    ) throws IOException;

    MessageDto findMessage(UUID messageId);

    List<MessageDto> findAllMessagesByChannelId(UUID channelId);

    MessageDto updateMessage(UUID messageId, MessageUpdateRequest dto);

    void deleteMessage(UUID messageId);
}
