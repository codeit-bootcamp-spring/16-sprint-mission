package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.NotNull;

public record PublicChannelUpdateRequest(
        String newName,
        String newDescription
) {

}
