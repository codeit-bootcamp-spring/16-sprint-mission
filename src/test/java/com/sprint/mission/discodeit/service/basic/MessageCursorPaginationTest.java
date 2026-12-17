package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.mapper.MessageCursorMapper;
import com.sprint.mission.discodeit.mapper.MessageMapperImpl;
import com.sprint.mission.discodeit.mapper.UserMapperImpl;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {"spring.test.database.replace=ANY", "spring.sql.init.mode=never",
        "spring.jpa.hibernate.ddl-auto=create-drop"})
@ActiveProfiles("test")
@Import({BasicMessageService.class, MessageCursorMapper.class, MessageMapperImpl.class,
        UserMapperImpl.class, BinaryContentMapperImpl.class})
class MessageCursorPaginationTest {

    @Autowired JdbcTemplate jdbc;
    @Autowired BasicMessageService service;
    @Autowired MessageCursorMapper cursors;
    @MockitoBean BinaryContentStorage storage;

    @Test
    void 같은_시각의_메시지가_날짜_커서에서만_누락된다() {
        UUID channelId = UUID.randomUUID();
        Instant time = Instant.parse("2026-12-17T10:00:00Z");
        jdbc.update("INSERT INTO channels (id, created_at, type, name) VALUES (?, ?, 'PUBLIC', ?)",
                channelId, time, "커서 테스트");
        for (int i = 1; i <= 5; i++) {
            jdbc.update("INSERT INTO messages (id, channel_id, created_at, content) VALUES (?, ?, ?, ?)",
                    new UUID(0, i), channelId, time, "메시지 " + i);
        }

        var page = PageRequest.of(0, 2);
        var first = service.findAllByChannelId(channelId, null, page);
        assertThat(first.getContent()).extracting(MessageDto::id)
                .containsExactly(new UUID(0, 5), new UUID(0, 4));
        var next = cursors.toNextCursor(first);
        assertThat(next).isNotNull();

        // 현재 결함 재현용 기대값이다. 날짜 단독 요청 정책을 확정하면 수정한다.
        var dateOnly = cursors.toCursor(next.createdAt(), null);
        var skipped = service.findAllByChannelId(channelId, dateOnly, page);
        assertThat(skipped.getContent()).isEmpty();
        assertThat(skipped.hasNext()).isFalse();

        // 같은 첫 페이지에서 ID까지 포함하면 나머지 세 건을 순서대로 읽는다.
        var composite = cursors.toCursor(next.createdAt(), next.id());
        var second = service.findAllByChannelId(channelId, composite, page);
        assertThat(second.getContent()).extracting(MessageDto::id)
                .containsExactly(new UUID(0, 3), new UUID(0, 2));
        var lastCursor = cursors.toNextCursor(second);
        assertThat(lastCursor).isNotNull();
        var last = service.findAllByChannelId(channelId, lastCursor, page);
        assertThat(last.getContent()).extracting(MessageDto::id).containsExactly(new UUID(0, 1));
        assertThat(cursors.toNextCursor(last)).isNull();
    }
}
