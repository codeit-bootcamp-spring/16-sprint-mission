package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.auth.AuthUserRequest;

public interface AuthService {
    UserDto login(AuthUserRequest authRequest);
}
