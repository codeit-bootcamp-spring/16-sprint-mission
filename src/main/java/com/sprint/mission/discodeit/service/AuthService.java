package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.AuthLoginRequest;
import com.sprint.mission.discodeit.dto.UserDto;

public interface AuthService {

    UserDto login(AuthLoginRequest request);
}