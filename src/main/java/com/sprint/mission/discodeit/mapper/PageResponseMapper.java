package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

@Component
public class PageResponseMapper {

    public <T> PageResponse<T> fromSlice(Slice<T> slice) {
        return from(slice, null);
    }

    public <T> PageResponse<T> fromPage(Page<T> page) {
        return from(page, page.getTotalElements());
    }

    private <T> PageResponse<T> from(Slice<T> slice, Long totalElements) {
        return new PageResponse<>(slice.getContent(), slice.getNumber(), slice.getSize(),
                slice.hasNext(), totalElements);
    }
}
