package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;

public class PageResponseMapper {

    private PageResponseMapper() {
    }

    // Slice → PageResponse (전체 개수는 모르니까 null)
    public static <E, D> PageResponse<D> fromSlice(Slice<E> slice, Function<E, D> toDto) {
        List<D> content = slice.getContent().stream()
                .map(toDto)
                .toList();

        return new PageResponse<>(
                content,
                slice.getNumber(),
                slice.getSize(),
                slice.hasNext(),
                null
        );
    }

    // Page → PageResponse (전체 개수 포함)
    public static <E, D> PageResponse<D> fromPage(Page<E> page, Function<E, D> toDto) {
        List<D> content = page.getContent().stream()
                .map(toDto)
                .toList();

        return new PageResponse<>(
                content,
                page.getNumber(),
                page.getSize(),
                page.hasNext(),
                page.getTotalElements()
        );
    }
}