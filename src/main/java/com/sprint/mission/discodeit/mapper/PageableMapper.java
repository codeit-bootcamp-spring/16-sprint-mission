package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.PageResponse;
import java.util.List;
import java.util.function.Function;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Slice;

@Mapper(
        componentModel = "spring",
        injectionStrategy = InjectionStrategy.CONSTRUCTOR
)
public interface PageableMapper {
    default <T, D, C> PageResponse<D> toPageResponse(Slice<T> slice,
                                                     Function<T, C> cursorExtractor,
                                                     Function<T, D> converter) {
        List<D> content = slice.getContent()
                .stream()
                .map(converter)
                .toList();

        C nextCursor = null;
        if (slice.hasNext()) {
            T lastContent = slice.getContent().get(content.size() - 1);
            nextCursor = cursorExtractor.apply(lastContent);
        }

        return new PageResponse<>(
                content,
                nextCursor,
                slice.getSize(),
                slice.hasNext(),
                null
        );
    }
}
