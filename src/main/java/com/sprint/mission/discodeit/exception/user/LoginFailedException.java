package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class LoginFailedException extends UserException {

  public LoginFailedException() {
    super(ErrorCode.LOGIN_FAILED, Map.of());
  }
}