package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.PageResponse;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

// Slice 및 Page 객체를 공통 페이지네이션 응답 DTO로 변환한다.
@Component
public class PageResponseMapper {

    // Slice 객체를 커서 기반 PageResponse 객체로 변환한다.
    // Slice는 전체 데이터의 개수를 조회하지 않으므로 totalElements는 null로 설정한다.
    public <T> PageResponse<T> fromSlice(
            Slice<T> slice, Object nextCursor) {

        return new PageResponse<>(
                slice.getContent(),
                slice.hasNext() ? nextCursor : null,
                slice.getSize(),
                slice.hasNext(),
                null
        );
    }


    // Page 객체를 커서 기반 PageResponse 객체로 변환한다.
    // Page는 전체 데이터의 개수를 제공하므로 totalElements에 해당 값을 설정한다.
    public <T> PageResponse<T> fromPage(
            Page<T> page, Object nextCursor) {

        return new PageResponse<>(
                page.getContent(),
                page.hasNext() ? nextCursor : null,
                page.getSize(),
                page.hasNext(),
                page.getTotalElements()
        );
    }
}
