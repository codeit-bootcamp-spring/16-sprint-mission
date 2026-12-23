package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.exception.message.CursorTimestampRequiredException;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.cursor.MessageCursor;

import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// 메시지의 요청 커서 및 다음 조회 커서를 생성하는 Mapper
@Component
public class MessageCursorMapper {

    // 요청받은 생성 시각과 메시지 ID를 커서 객체로 변환한다.
    // API v1.2의 날짜형 커서와 기존 복합 커서를 모두 지원한다.
    public MessageCursor toCursor(
            Instant cursor, UUID cursorId) {

        // 1. 커서 정보가 모두 없는 경우 null을 반환한다.
        if (cursor == null && cursorId == null) {
            return null;
        }

        // 2. 메시지 ID만 전달한 경우 예외를 발생시킨다.
        if (cursor == null) {
            throw new CursorTimestampRequiredException();
        }

        // 3. 생성 시각 및 선택적인 메시지 ID를 커서 객체로 변환한다.
        return new MessageCursor(cursor, cursorId);
    }

    // 조회된 마지막 메시지를 기준으로 다음 조회 커서를 생성한다.
    // 다음 페이지가 존재하지 않거나 조회 결과가 비어 있으면 null을 반환한다.
    public MessageCursor toNextCursor(
            Slice<MessageDto> messageSlice) {

        if (!messageSlice.hasNext() || !messageSlice.hasContent()) {
            return null;
        }

        List<MessageDto> messages = messageSlice.getContent();

        MessageDto lastMessage =
                messages.get(messages.size() - 1);

        return new MessageCursor(
                lastMessage.createdAt(),
                lastMessage.id()
        );
    }
}
