package com.sprint.mission.discodeit.dto.request;

public record ReadStatusCreateRequest(java.util.UUID userId, java.util.UUID channelId, java.time.Instant lastReadAt) {}
