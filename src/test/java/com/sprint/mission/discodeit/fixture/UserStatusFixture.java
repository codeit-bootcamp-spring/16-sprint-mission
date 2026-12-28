package com.sprint.mission.discodeit.fixture;

import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import org.springframework.test.util.ReflectionTestUtils;

public class UserStatusFixture {
    public static UserStatus defaultUserStatus() {
        return builder().build();
    }

    @Builder
    private static UserStatus create(UUID id, User user, Instant lastActiveAt) {
        User owner = user != null ? user : UserFixture.defaultUser();
        UserStatus userStatus = new UserStatus(owner, lastActiveAt);
        if (id != null) {
            ReflectionTestUtils.setField(userStatus, "id", id);
        }
        return userStatus;
    }

    public static class UserStatusBuilder {
        private Instant lastActiveAt = Instant.now();
    }
}
