package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapperImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PageResponseMapperTest {

    private final PageResponseMapper mapper = new PageResponseMapperImpl();

    @Test
    void mapsSliceWithoutTotal() {
        var slice = new SliceImpl<>(List.of("message"), PageRequest.of(0, 1), true);

        assertEquals(new PageResponse<>(List.of("message"), "message", 1, true, null), mapper.fromSlice(slice, value -> value));
    }

    @Test
    void mapsPageWithTotal() {
        var page = new PageImpl<>(List.of(3, 4), PageRequest.of(1, 2), 5);

        assertEquals(new PageResponse<>(List.of(3, 4), 4, 2, true, 5L), mapper.fromPage(page, value -> value));
    }
}
