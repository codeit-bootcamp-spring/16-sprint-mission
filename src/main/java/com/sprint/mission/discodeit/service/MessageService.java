package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.cursor.MessageCursor;
import com.sprint.mission.discodeit.dto.request.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.message.MessageUpdateRequest;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface MessageService {

    // 생성 기능(메시지 생성)
    MessageDto createMessage(
            MessageCreateRequest request, List<MultipartFile> attachments
    );

    // 단건 조회 기능(메시지 id 조회)
    MessageDto readMessage(UUID id);

    // 전체 조회 기능
    List<MessageDto> readAllMessage();

    // 채널 ID, 커서 및 페이징 정보를 기준으로 메시지 목록을 조회한다.
    // 날짜형 커서와 기존 복합 커서 방식을 모두 지원한다.
    // 전체 메시지 개수는 조회하지 않고 다음 페이지의 존재 여부만 확인한다.
    Slice<MessageDto> findAllByChannelId(
            UUID channelId, MessageCursor cursor, Pageable pageable
    );

    // 수정 기능(메시지 ID와 새로운 내용 전달)
    MessageDto updateMessage(
            UUID messageId, MessageUpdateRequest request
    );

    // 삭제 기능(메시지 id를 찾아서 메시지 삭제)
    void deleteMessage(UUID id);
}