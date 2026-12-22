package com.sprint.mission.discodeit.exception;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class ErrorCodeStatusMapper {

    public HttpStatus toStatus(ErrorCode errorCode) {
        return switch (errorCode) {
            case USER_NOT_FOUND, USER_STATUS_NOT_FOUND, CHANNEL_NOT_FOUND, MESSAGE_NOT_FOUND,
                 READ_STATUS_NOT_FOUND, BINARY_CONTENT_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case DUPLICATE_USER, DUPLICATE_USER_STATUS, DUPLICATE_BINARY_CONTENT,
                 INVALID_USER_CREDENTIALS, PRIVATE_CHANNEL_UPDATE, VALIDATION_FAILED,
                 INVALID_REQUEST -> HttpStatus.BAD_REQUEST;
            case BINARY_CONTENT_IO_ERROR, INTERNAL_SERVER_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}