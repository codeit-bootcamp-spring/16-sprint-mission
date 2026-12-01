package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.dto.MessageDto;

import java.util.List;

public record MessagePageResponse(List<MessageDto> content, int number, int size, boolean hasNext) {
}
