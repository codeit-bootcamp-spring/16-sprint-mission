package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.request.auth.LoginRequest;

public interface AuthService {

    // 로그인 기능
    UserDto login(LoginRequest request);
}
