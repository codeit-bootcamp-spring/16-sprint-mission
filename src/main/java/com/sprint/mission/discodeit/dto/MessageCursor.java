package com.sprint.mission.discodeit.dto;

import java.time.Instant;
import java.util.UUID;

public record MessageCursor(Instant createdAt, UUID id) {}
