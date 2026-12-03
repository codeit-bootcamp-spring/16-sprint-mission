package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

@Component
public class PageResponseMapper {

    public <E, D> PageResponse<D> fromSlice(Slice<E> slice,
                                            Function<E, D> toDto,
                                            Function<E, Object> cursorOf) {
        List<E> entities = slice.getContent();
        List<D> content = entities.stream()
                .map(toDto)
                .toList();

        Object nextCursor = null;
        if (slice.hasNext() && !entities.isEmpty()) {
            E last = entities.get(entities.size() - 1);
            nextCursor = cursorOf.apply(last);
        }

        return new PageResponse<>(
                content,
                nextCursor,
                slice.getSize(),
                slice.hasNext(),
                null            // Slice는 전체 개수를 알 수 없으므로 null
        );
    }
}
