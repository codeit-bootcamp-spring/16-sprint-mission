package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.PageResponse;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Slice;

import java.util.List;
import java.util.function.Function;

@Mapper(componentModel = "spring")
public interface PageableMapper {
    default <T, D> PageResponse<D> toPageResponse(Slice<T> slice, Object nextCursor, Function<T, D> converter) {
        List<D> content = slice.getContent()
                .stream()
                .map(converter)
                .toList();

        return new PageResponse<>(
                content,
                nextCursor,
                slice.getSize(),
                slice.hasNext(),
                null
        );
    }
}
