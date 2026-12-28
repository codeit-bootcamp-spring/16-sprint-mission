package com.sprint.mission.discodeit.exception.readstatus;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class ReadStatusAlreadyExistException extends DiscodeitException {

  public ReadStatusAlreadyExistException(
      UUID userId,
      UUID channelId
  ) {
    super(
        ErrorCode.READ_STATUS_ALREADY_EXISTS,
        Map.of(
            "userId", String.valueOf(userId),
            "channelId", String.valueOf(channelId)
        )
    );
  }
}