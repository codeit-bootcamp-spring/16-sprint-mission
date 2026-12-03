package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.MessageDto;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface MessageService {
  MessageDto create(
      MessageCreateRequest request, List<BinaryContentCreateRequest> attachmentRequest);

  MessageDto findById(UUID id);

  List<MessageDto> findAll();

  List<MessageDto> findAllByChannelId(UUID channelId);

  MessageDto update(UUID id, MessageUpdateRequest request);

  void delete(UUID id);

  PageResponse<MessageDto> findAllByChannelId(UUID channelId, Instant cursor, Pageable pageable);
}
