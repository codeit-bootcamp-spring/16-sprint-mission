package com.sprint.mission.discodeit.dto.request;

public record UpdatePart(
        String newUsername,
        String newEmail,
        String newPassword
) {
}
