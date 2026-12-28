package com.sprint.mission.discodeit.exception.channel;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class InvalidChannelOperationException extends ChannelException {

  public InvalidChannelOperationException(String reason) {
    super(
        ErrorCode.CHANNEL_OPERATION_INVALID,
        Map.of("reason", reason)
    );
  }
}