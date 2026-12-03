package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.readstatus.*;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.DuplicateResourceException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.readstatus.ReadStatusNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ReadStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
/*
@Transactional은, 엔티티를 EntityManager가 관리하는 영속성 컨텍스트에 등록하고,
Service 메서드가 실행되는 동안 영속 상태를 유지하기 위해서도 @Transactional을 사용합니다.
모든 작업이 정상적으로 완료되면 commit()을 호출합니다.
@Transactional은 Rollback 위해서만 사용되는것이 아닙니다.
 */
@Transactional(readOnly = true)
public class BasicReadStatusService implements ReadStatusService {
    private final ReadStatusRepository readStatusRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusMapper readStatusMapper;

    @Override
    @Transactional
    public ReadStatusDto create(ReadStatusCreateRequest request) {
        User user = this.userRepository.findById(request.userId())
                .orElseThrow(() -> new UserNotFoundException(
                        "ID가 " + request.userId() + "인 사용자를 찾을 수 없습니다."
                ));
        Channel channel = this.channelRepository.findById(request.channelId())
                .orElseThrow(() -> new ChannelNotFoundException(
                        "ID가 " + request.channelId() + "인 채널을 찾을 수 없습니다."
                ));

        if (this.readStatusRepository.existsByUserIdAndChannelId(
                request.userId(), request.channelId())) {
            throw new DuplicateResourceException(
                    "해당 사용자와 채널에 대한 메시지 수신 정보가 이미 존재합니다. 사용자 ID: "
                            + request.userId() + ", 채널 ID: " + request.channelId()
            );
        }

        ReadStatus readStatus = new ReadStatus(user, channel);

        if (request.lastReadAt() != null) {
            readStatus.setLastReadAt(request.lastReadAt());
        }

        readStatus = readStatusRepository.save(readStatus);

        return this.readStatusMapper.toDto(readStatus);
    }

    @Override
    public ReadStatusDto find(UUID readStatusId) {
        ReadStatus readStatus = this.findReadStatusEntity(readStatusId);

        return this.readStatusMapper.toDto(readStatus);
    }
    
    // Spring의 기본 프록시 방식에서는, private 메서드에 @Transactional을 직접 선언해도 적용되지 않습니다.
    private ReadStatus findReadStatusEntity(UUID readStatusId) {
        return this.readStatusRepository.findById(readStatusId)
                .orElseThrow(() -> new ReadStatusNotFoundException(
                        "ID가 " + readStatusId + "인 메시지 수신 정보를 찾을 수 없습니다."
                ));
    }


    @Override
    public ReadStatusListResponse findAllByUserId(UUID userId) {
        if (!this.userRepository.existsById(userId)) {
            throw new UserNotFoundException(
                    "ID가 " + userId + "인 사용자를 찾을 수 없습니다."
            );
        }

        /*
        List<ReadStatus> readStatuses = this.readStatusRepository.findAllByUserId(userId);

        List<ReadStatusDto> readStatusDtos = readStatuses.stream()
                .map(this.readStatusMapper::toDto)
                .toList();
         */

        List<ReadStatusDto> readStatusDtos =
                this.readStatusRepository.findAllDtosByUserId(userId);

        return new ReadStatusListResponse(readStatusDtos);
    }

    @Override
    @Transactional
    public ReadStatusDto update(UUID readStatusID, ReadStatusUpdateRequest request) {
        ReadStatus readStatus = this.findReadStatusEntity(readStatusID);

        readStatus.updateLastReadAt(request.newLastReadAt());

        this.readStatusRepository.flush();

        return this.readStatusMapper.toDto(readStatus);
    }

    @Override
    @Transactional
    public void delete(UUID readStatusId) {
        if (!this.readStatusRepository.existsById(readStatusId)) {
            throw new ReadStatusNotFoundException(
                    "ID가 " + readStatusId + "인 메시지 수신 정보를 찾을 수 없습니다."
            );
        }

        this.readStatusRepository.deleteById(readStatusId);
    }
}
