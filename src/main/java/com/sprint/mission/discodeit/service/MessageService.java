
package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.MessagePageResponse;

import java.util.UUID;

public interface MessageService {

    MessageDto create(MessageCreateRequest request);

    MessagePageResponse findAllByChannelId(UUID channelId, int page);

    MessageDto update(MessageUpdateRequest request);

    void delete(UUID id);

    void deleteAllByChannelId(UUID channelId);

}
