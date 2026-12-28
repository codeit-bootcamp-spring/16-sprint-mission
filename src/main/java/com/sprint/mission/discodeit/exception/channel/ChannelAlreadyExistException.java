package com.sprint.mission.discodeit.exception.channel;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class ChannelAlreadyExistException extends ChannelException {

  public ChannelAlreadyExistException(String name) {
    super(
        ErrorCode.CHANNEL_ALREADY_EXISTS,
        Map.of("name", name)
    );
  }
}