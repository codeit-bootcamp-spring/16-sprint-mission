package com.sprint.mission.discodeit.fixture;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import java.util.UUID;
import lombok.Builder;
import org.springframework.test.util.ReflectionTestUtils;

public class ReadStatusFixture {
    public static ReadStatus defaultReadStatus() {
        return builder().build();
    }

    @Builder
    private static ReadStatus create(UUID id, User user, Channel channel) {
        ReadStatus readStatus = new ReadStatus(
                user != null ? user : UserFixture.defaultUser(),
                channel != null ? channel : ChannelFixture.defaultChannel());
        if (id != null) {
            ReflectionTestUtils.setField(readStatus, "id", id);
        }
        return readStatus;
    }
}
