package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.dto.response.BinaryContentDto;
public record UserDto(java.util.UUID id, String username, String email, BinaryContentDto profile, boolean online) {}
