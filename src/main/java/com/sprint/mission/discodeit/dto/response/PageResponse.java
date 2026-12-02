package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.dto.data.UserStatusDto;

import java.util.List;

public class PageResponse<T> {

    List<T> content;
    Object nextCursor;
    int size;
    boolean hasNext;
    Long totalElements;

}
