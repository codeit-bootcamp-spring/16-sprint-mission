package com.sprint.mission.discodeit.fixture;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import org.springframework.test.util.ReflectionTestUtils;

public class UserFixture {
    public static User defaultUser() {
        return builder().build();
    }

    public static UserCreateRequest defaultCreateRequest() {
        return new UserCreateRequest("김코드", "kimcode1234@codeit.com", "asdf1234!@");
    }

    public static UserUpdateRequest defaultUpdateRequest() {
        return new UserUpdateRequest("이자바", null, "qwer123@!");
    }

    public static UserDto defaultDto() {
        BinaryContentDto profile = BinaryContentFixture.defaultDto();
        return new UserDto(UUID.randomUUID(), "김코드", "kimcode1234@codeit.com", profile, true);
    }

    // 매퍼가 status를 읽으므로 항상 함께 생성. id는 단위 테스트에서만 지정
    @Builder
    private static User create(
            UUID id,
            String username,
            String email,
            String password,
            BinaryContent profile
    ) {
        User user = new User(username, email, password);
        user.setProfile(profile);
        UserStatus userStatus = new UserStatus(user, Instant.now());

        if (id != null) {
            ReflectionTestUtils.setField(user, "id", id);
        }
        return user;
    }

    public static class UserBuilder {
        private String username = "김코드";
        private String email = "kimcode1234@codeit.com";
        private String password = "asdf1234!@";
    }
}
