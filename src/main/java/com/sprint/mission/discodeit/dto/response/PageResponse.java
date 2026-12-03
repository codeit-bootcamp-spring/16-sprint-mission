package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.dto.data.UserStatusDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class PageResponse<T> {

    List<T> content;
    Object nextCursor;
    int size;
    boolean hasNext;
    Long totalElements;

}
