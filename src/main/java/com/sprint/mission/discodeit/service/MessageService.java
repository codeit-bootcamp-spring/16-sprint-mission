
package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.MessageCursor;
import com.sprint.mission.discodeit.dto.response.OffsetPageResponse;
import com.sprint.mission.discodeit.dto.response.PageResponse;

import java.util.UUID;

public interface MessageService {

    MessageDto create(MessageCreateRequest request);

    OffsetPageResponse<MessageDto> findAllByChannelId(UUID channelId, int page);

    PageResponse<MessageDto> findAllByChannelId(UUID channelId, MessageCursor cursor, int size);

    MessageDto update(MessageUpdateRequest request);

    void delete(UUID id);

    void deleteAllByChannelId(UUID channelId);

}
