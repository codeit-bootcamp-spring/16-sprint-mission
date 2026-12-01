package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

import java.util.function.Function;

@Component
public class PageResponseMapper {
    public <T> PageResponse<T> fromSlice(Slice<T> slice) {
        return new PageResponse<>(slice.getContent(), slice.getNumber(),
                slice.getSize(), slice.hasNext(), null);
    }

    public <T> PageResponse<T> fromPage(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(),
                page.getSize(), page.hasNext(), page.getTotalElements());
    }

    public <T, R> PageResponse<R> fromSlice(Slice<T> slice, Function<T, R> converter) {
        return new PageResponse<>(slice.getContent().stream().map(converter).toList(),
                slice.getNumber(), slice.getSize(), slice.hasNext(), null);
    }

    public <T, R> PageResponse<R> fromPage(Page<T> page, Function<T, R> converter) {
        return new PageResponse<>(page.getContent().stream().map(converter).toList(),
                page.getNumber(), page.getSize(), page.hasNext(), page.getTotalElements());
    }
}
