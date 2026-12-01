package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.entity.BinaryContent;
import java.util.UUID;

public record UserDto(
    UUID id,
    String username,
    String email,
    BinaryContent profile,
    boolean online) {}
