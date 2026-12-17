package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.type.ChannelType;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChannelRepository extends JpaRepository<Channel, UUID> {

    // 채널 유형과 이름을 기준으로 중복 여부를 확인한다.
    boolean existsByTypeAndName(ChannelType type, String name);

    // 수정 대상 채널을 제외하고 채널 이름의 중복 여부를 확인한다.
    boolean existsByTypeAndNameAndIdNot(ChannelType type, String name, UUID id);

    // 지정한 채널 유형에 해당하는 채널 목록을 조회한다.
    List<Channel> findAllByType(ChannelType type);
}
