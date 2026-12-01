package com.sprint.mission.discodeit.dto.request;

public record MessageCreateRequest(String content, java.util.UUID channelId, java.util.UUID authorId) {}
