package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.mapper.MessageCursorMapper;
import com.sprint.mission.discodeit.mapper.MessageMapperImpl;
import com.sprint.mission.discodeit.mapper.UserMapperImpl;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import org.junit.jupiter.api.BeforeEach;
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

    private final UUID channelId = UUID.randomUUID();
    private final Instant time = Instant.parse("2026-12-17T10:00:00Z");
    private final PageRequest page = PageRequest.of(0, 2);

    private void insertMessage(int id, Instant createdAt) {
        jdbc.update("INSERT INTO messages (id, channel_id, created_at, content) VALUES (?, ?, ?, ?)",
                new UUID(0, id), channelId, createdAt, "메시지 " + id);
    }

    // 같은 시각에 생성된 5건을 2건씩 요청해 페이지 경계가 동일 시각의 메시지 사이에 생기도록 한다.
    @BeforeEach
    void setUp() {
        jdbc.update("INSERT INTO channels (id, created_at, type, name) VALUES (?, ?, 'PUBLIC', ?)",
                channelId, time, "커서 테스트");
        for (int i = 1; i <= 5; i++) {
            insertMessage(i, time);
        }
    }

    @Test
    void 최초_조회에서_동일_시각의_메시지를_모두_반환한다() {
        var first = service.findAllByChannelId(channelId, null, page);
        assertThat(first.getContent()).extracting(MessageDto::id)
                .containsExactly(new UUID(0, 5), new UUID(0, 4), new UUID(0, 3),
                        new UUID(0, 2), new UUID(0, 1));
        assertThat(first.hasNext()).isFalse();
        assertThat(cursors.toNextCursor(first)).isNull();
    }

    @Test
    void 날짜_커서로_여러_페이지를_누락과_중복_없이_조회한다() {
        // 기준 시각 앞뒤에 메시지를 배치해 최신 2건, 같은 시각 5건, 가장 오래된 1건 순으로 검증한다.
        insertMessage(7, time.plusSeconds(2));
        insertMessage(6, time.plusSeconds(1));
        insertMessage(0, time.minusSeconds(1));

        var first = service.findAllByChannelId(channelId, null, page);
        assertThat(first.getContent()).extracting(MessageDto::id)
                .containsExactly(new UUID(0, 7), new UUID(0, 6));
        var next = cursors.toNextCursor(first);
        var second = service.findAllByChannelId(channelId, cursors.toCursor(next.createdAt(), null), page);
        assertThat(second.getContent()).extracting(MessageDto::id)
                .containsExactly(new UUID(0, 5), new UUID(0, 4), new UUID(0, 3),
                        new UUID(0, 2), new UUID(0, 1));
        var lastCursor = cursors.toNextCursor(second);
        assertThat(lastCursor.id()).isEqualTo(new UUID(0, 1));
        var last = service.findAllByChannelId(channelId, cursors.toCursor(lastCursor.createdAt(), null), page);
        assertThat(last.getContent()).extracting(MessageDto::id).containsExactly(new UUID(0, 0));
        assertThat(last.hasNext()).isFalse();
    }

    @Test
    void 경계_메시지가_한_번의_추가_조회보다_많아도_누락되지_않는다() {
        for (int i = 6; i <= 105; i++) {
            insertMessage(i, time);
        }
        var first = service.findAllByChannelId(channelId, null, page);
        assertThat(first.getContent()).extracting(MessageDto::id).hasSize(105).doesNotHaveDuplicates();
        assertThat(first.hasNext()).isFalse();
    }

    @Test
    void 복합_커서는_동일_시각에서도_요청한_크기를_유지한다() {
        var composite = cursors.toCursor(time, new UUID(0, 4));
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
