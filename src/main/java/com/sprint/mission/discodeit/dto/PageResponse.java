package com.sprint.mission.discodeit.dto;

import org.springframework.data.domain.Slice;

import java.util.List;

public record PageResponse<T>(
        List<T> content,
        Object nextCursor,
        int size,
        boolean hasNext
) {
    public static <T> PageResponse<T> of(Slice<T> slice, Object nextCursor) {
        return new PageResponse<>(
                slice.getContent(),
                nextCursor,
                slice.getSize(),
                slice.hasNext()
        );
    }
}
