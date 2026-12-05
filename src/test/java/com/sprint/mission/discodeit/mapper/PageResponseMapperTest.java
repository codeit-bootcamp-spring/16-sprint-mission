package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageResponseMapperTest {

    @Test
    void sliceDoesNotQueryTotalCount() {
        PageResponseMapper mapper = new PageResponseMapper();
        SliceImpl<Integer> slice = new SliceImpl<>(
                List.of(1, 2, 3), PageRequest.of(0, 50), true
        );

        PageResponse<String> response = mapper.fromSlice(slice, Object::toString);

        assertEquals(List.of("1", "2", "3"), response.content());
        assertEquals(0, response.number());
        assertEquals(50, response.size());
        assertTrue(response.hasNext());
        assertNull(response.totalElements());
    }
}
