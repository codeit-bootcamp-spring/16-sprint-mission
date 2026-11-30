package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    // 채널 ID를 기준으로 해당 채널의 모든 메시지를 조회한다.
    List<Message> findAllByChannel_Id(UUID channelId);

    // 채널 ID를 기준으로 해당 채널의 모든 메시지를 삭제한다.
    void deleteByChannel_Id(UUID channelId);
}