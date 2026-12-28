package com.sprint.mission.discodeit.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

@AllArgsConstructor
@Getter
public class PageResponse<T> {
    private List<T> content;
    private Object nextCursor;
    private int size;
    private boolean hasNext;
    private Long totalElements;

}
