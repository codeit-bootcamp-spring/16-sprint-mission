package com.sprint.mission.discodeit.mapper;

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

    // 요청받은 생성 시각과 메시지 ID를 복합 커서로 변환한다.
    // 최초 조회인 경우 null을 반환한다.
    public MessageCursor toCursor(
            Instant cursorCreatedAt, UUID cursorId) {

        if (cursorCreatedAt == null && cursorId == null) {
            return null;
        }

        return new MessageCursor(cursorCreatedAt, cursorId);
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
