
package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PageResponseMapperTest {

    private final PageResponseMapper mapper =
        new PageResponseMapper();

    @Test
    void Slice를DTO로변환할수있다() {
        SliceImpl<Integer> slice = new SliceImpl<>(
            List.of(1, 2, 3),
            PageRequest.of(0, 2),
            true
        );

        PageResponse<String> result =
            mapper.fromSlice(slice, Object::toString);

        assertThat(result.content())
            .containsExactly("1", "2", "3");

        assertThat(result.size()).isEqualTo(2);
        assertThat(result.hasNext()).isTrue();
        assertThat(result.nextCursor()).isNull();
        assertThat(result.totalElements()).isNull();
    }

    @Test
    void 다음페이지가있으면마지막값으로커서를생성한다() {
        SliceImpl<Integer> slice = new SliceImpl<>(
            List.of(10, 20),
            PageRequest.of(0, 2),
            true
        );

        PageResponse<String> result = mapper.fromSlice(
            slice,
            Object::toString,
            number -> "cursor-" + number
        );

        assertThat(result.nextCursor()).isEqualTo("cursor-20");
        assertThat(result.hasNext()).isTrue();
    }

    @Test
    void 다음페이지가없으면커서가없다() {
        SliceImpl<Integer> slice = new SliceImpl<>(
            List.of(10, 20),
            PageRequest.of(0, 2),
            false
        );

        PageResponse<String> result = mapper.fromSlice(
            slice,
            Object::toString,
            number -> "cursor-" + number
        );

        assertThat(result.nextCursor()).isNull();
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    void 빈Slice도정상적으로변환한다() {
        SliceImpl<Integer> slice = new SliceImpl<>(
            List.of(),
            PageRequest.of(0, 50),
            false
        );

        PageResponse<String> result = mapper.fromSlice(
            slice,
            Object::toString,
            number -> "cursor-" + number
        );

        assertThat(result.content()).isEmpty();
        assertThat(result.nextCursor()).isNull();
        assertThat(result.totalElements()).isNull();
    }
}
