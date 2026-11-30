package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.ReadStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadStatusRepository extends JpaRepository<ReadStatus, UUID> {

    // 채널 ID를 기준으로 해당 채널의 모든 읽기 상태를 조회한다.
    List<ReadStatus> findAllByChannel_Id(UUID channelId);

    // 사용자 ID를 기준으로 해당 사용자의 모든 읽기 상태를 조회한다.
    List<ReadStatus> findAllByUser_Id(UUID userId);

    // 사용자 ID와 채널 ID를 기준으로 읽기 상태를 단건 조회한다.
    Optional<ReadStatus> findByUser_IdAndChannel_Id(UUID userId, UUID channelId);

    // 채널 ID를 기준으로 해당 채널의 모든 읽기 상태를 삭제한다.
    void deleteByChannel_Id(UUID channelId);

    // 사용자 ID를 기준으로 해당 사용자의 모든 읽기 상태를 삭제한다.
    void deleteByUser_Id(UUID userId);

    // 사용자 ID와 채널 ID를 기준으로 읽기 상태를 삭제한다.
    void deleteByUser_IdAndChannel_Id(UUID userId, UUID channelId);
}