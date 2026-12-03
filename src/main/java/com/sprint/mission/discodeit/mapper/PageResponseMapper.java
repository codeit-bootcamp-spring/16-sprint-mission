package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

@Component
public class PageResponseMapper {

    public <T> PageResponse<T> fromSlice(Slice<T> slice, Object nextCursor) {
        /*
        // Slice의 구현 클래스
        public class SliceImpl<T> implements Slice<T> {
            private List<T> content;
            private Pageable pageable;
            private boolean hasNext;

            // 생성자 및 메서드 생략
        }
         */
        return new PageResponse<>(
                slice.getContent(),
                // getNumber()와 getSize()는
                // Slice 구현체 객체 내부의 Pageable객체로 부터 정보를 가져옵니다.
                nextCursor,
                // slice.getNumber(),
                slice.getSize(),
                slice.hasNext(),
                null
        );
    }

    /*
    public <T> PageResponse<T> fromPage(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.hasNext(),
                page.getTotalElements()
        );
    }
     */
}