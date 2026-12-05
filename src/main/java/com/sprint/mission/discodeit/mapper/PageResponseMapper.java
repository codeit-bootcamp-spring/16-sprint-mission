
package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

@Component
public class PageResponseMapper {

    public <T> PageResponse<T> fromSlice(Slice<T> slice) {
        return new PageResponse<>(
                slice.getContent(),
                null,
                slice.getSize(),
                slice.hasNext(),
                null
        );
    }

    public <T, R> PageResponse<R> fromSlice(
            Slice<T> slice,
            Function<T, R> converter
    ) {
        List<R> content = slice.getContent()
                .stream()
                .map(converter)
                .toList();

        return new PageResponse<>(
                content,
                null,
                slice.getSize(),
                slice.hasNext(),
                null
        );
    }

    public <T, R> PageResponse<R> fromSlice(
            Slice<T> slice,
            Function<T, R> converter,
            Function<T, ?> cursorExtractor
    ) {
        List<R> content = slice.getContent()
                .stream()
                .map(converter)
                .toList();

        Object nextCursor = null;

        if (slice.hasNext() && !slice.isEmpty()) {
            T lastItem = slice.getContent()
                    .get(slice.getNumberOfElements() - 1);

            nextCursor = cursorExtractor.apply(lastItem);
        }

        return new PageResponse<>(
                content,
                nextCursor,
                slice.getSize(),
                slice.hasNext(),
                null
        );
    }

    public <T> PageResponse<T> fromPage(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                null,
                page.getSize(),
                page.hasNext(),
                page.getTotalElements()
        );
    }

    public <T, R> PageResponse<R> fromPage(
            Page<T> page,
            Function<T, R> converter
    ) {
        List<R> content = page.getContent()
                .stream()
                .map(converter)
                .toList();

        return new PageResponse<>(
                content,
                null,
                page.getSize(),
                page.hasNext(),
                page.getTotalElements()
        );
    }
}
