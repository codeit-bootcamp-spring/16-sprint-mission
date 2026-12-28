package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface ChannelRepository extends JpaRepository<Channel, UUID> {
    List<Channel> findAllByType(ChannelType type);
    @Query("SELECT c FROM Channel c WHERE c.type = :publicType OR EXISTS " +
           "(SELECT r.id FROM ReadStatus r WHERE r.channel = c AND r.user.id = :userId)")
    List<Channel> findAccessible(@Param("userId") UUID userId,
                                 @Param("publicType") ChannelType publicType);
}
