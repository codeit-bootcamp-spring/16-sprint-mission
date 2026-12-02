package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    // 채널 ID를 기준으로 해당 채널의 모든 메시지를 조회한다.
    List<Message> findAllByChannel_Id(UUID channelId);

    // 채널 ID와 페이징 조건을 기준으로 메시지 목록을 조회한다.
    // 전체 메시지 개수는 조회하지 않고 다음 페이지의 존재 여부만 확인한다.
    Slice<Message> findAllByChannel_Id(
            UUID channelId, Pageable pageable
    );

    // 채널 ID를 기준으로 해당 채널의 모든 메시지를 삭제한다.
    void deleteByChannel_Id(UUID channelId);
}