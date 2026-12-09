package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.authentication.LoginRequest;
import com.sprint.mission.discodeit.dto.authentication.LoginResponse;
import com.sprint.mission.discodeit.dto.user.UserDto;

public interface AuthService {
    UserDto login(LoginRequest loginRequest);
}
