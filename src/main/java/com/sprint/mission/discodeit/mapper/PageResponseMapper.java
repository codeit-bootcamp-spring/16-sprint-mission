package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface PageResponseMapper {

    default <T> PageResponse<T> fromSlice(Slice<T> slice) {
        return from(slice, null);
    }

    default <T> PageResponse<T> fromPage(Page<T> page) {
        return from(page, page.getTotalElements());
    }

    private <T> PageResponse<T> from(Slice<T> slice, Long totalElements) {
        return new PageResponse<>(slice.getContent(), slice.getNumber(), slice.getSize(),
                slice.hasNext(), totalElements);
    }
}
