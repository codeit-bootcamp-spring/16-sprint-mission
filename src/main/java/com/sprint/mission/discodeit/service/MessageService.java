package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageFindAllRequest;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface MessageService {
    PageResponse<MessageDto> findMessagesByChannelIdWithCursor(MessageFindAllRequest pageRequest, Pageable pageable);

    MessageDto create(MessageCreateRequest createRequest,
                      List<MultipartFile> attachments);

    MessageDto update(UUID id, MessageUpdateRequest updateRequest);

    MessageDto findById(UUID id);

    void delete(UUID id);
}
