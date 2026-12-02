package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import java.util.function.Function;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface PageResponseMapper {

    default <T> PageResponse<T> fromSlice(Slice<T> slice, Function<? super T, ?> cursorOf) {
        return from(slice, cursorOf, null);
    }

    default <T> PageResponse<T> fromPage(Page<T> page, Function<? super T, ?> cursorOf) {
        return from(page, cursorOf, page.getTotalElements());
    }

    private <T> PageResponse<T> from(Slice<T> slice, Function<? super T, ?> cursorOf, Long totalElements) {
        var content = slice.getContent();
        Object nextCursor = slice.hasNext() && !content.isEmpty()
                ? cursorOf.apply(content.get(content.size() - 1))
                : null;
        return new PageResponse<>(content, nextCursor, slice.getSize(),
                slice.hasNext(), totalElements);
    }
}
