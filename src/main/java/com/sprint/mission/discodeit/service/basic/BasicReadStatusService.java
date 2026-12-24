package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.readstatus.DuplicateReadStatusException;
import com.sprint.mission.discodeit.exception.readstatus.PrivateChannelReadStatusException;
import com.sprint.mission.discodeit.exception.readstatus.ReadStatusNotFoundException;
import com.sprint.mission.discodeit.exception.user.ReferencedUserNotFoundException;
import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.dto.request.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.readstatus.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.service.ReadStatusService;
import com.sprint.mission.discodeit.entity.type.ChannelType;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicReadStatusService implements ReadStatusService {

    // 읽음 상태 및 관련 데이터를 관리하기 위한 Repository
    private final ReadStatusRepository readStatusRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;

    // 읽음 상태의 DTO 변환을 담당하는 Mapper
    private final ReadStatusMapper readStatusMapper;

    // 읽음 상태 생성 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public ReadStatusDto create(ReadStatusCreateRequest request) {

        // 1. 사용자가 실제로 존재하는지 확인한다.
        User user = userRepository.findById(request.userId())
                .orElseThrow(() ->
                        new ReferencedUserNotFoundException(request.userId()));

        // 2. 채널이 실제로 존재하는지 확인한다.
        Channel channel = channelRepository.findById(request.channelId())
                .orElseThrow(() ->
                        new ChannelNotFoundException(request.channelId()));

        // 3. 중복 검사를 먼저 수행하므로 PRIVATE 채널의 기존 참여자도 중복 요청으로 처리된다.
        // 어떤 조합이 중복됐는지 확인할 수 있도록 예외에 userId와 channelId를 함께 전달한다.
        readStatusRepository.findByUser_IdAndChannel_Id(
                user.getId(), channel.getId()
        ).ifPresent(readStatus -> {
            throw new DuplicateReadStatusException(request.userId(), request.channelId());
        });

        // 4. PRIVATE 채널에서는 읽음 상태가 참여 자격의 근거가 된다.
        // 비참여자가 이 API로 참여 권한을 얻지 못하도록 채널 생성 시에만 읽음 상태를 만든다.
        if (channel.getType() == ChannelType.PRIVATE) {
            throw new PrivateChannelReadStatusException(request.channelId());
        }

        // 5. 요청받은 마지막 읽은 시각을 확인한다.
        // 읽은 시각이 전달되지 않은 경우 현재 시각으로 설정한다.
        Instant lastReadAt = request.lastReadAt() != null
                ? request.lastReadAt()
                : Instant.now();

        // 6. 사용자와 채널 엔티티를 전달하여 읽음 상태를 생성한다.
        ReadStatus readStatus = new ReadStatus(
                user,
                channel,
                lastReadAt
        );

        // 7. 생성한 읽음 상태를 저장하고 DTO로 변환하여 반환한다.
        ReadStatus savedReadStatus =
                readStatusRepository.save(readStatus);

        return readStatusMapper.toDto(savedReadStatus);
    }

    // 읽음 상태 단건 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public ReadStatus find(UUID id) {
        return readStatusRepository.findById(id)
                .orElseThrow(() ->
                        new ReadStatusNotFoundException(id));
    }

    // 특정 사용자의 읽음 상태 목록을 읽기 전용 트랜잭션으로 조회한다.
    @Transactional(readOnly = true)
    @Override
    public List<ReadStatusDto> findAllByUserId(UUID userId) {

        // 1. 사용자가 실제로 존재하는지 확인한다.
        if (!userRepository.existsById(userId)) {
            throw new ReferencedUserNotFoundException(userId);
        }

        // 2. 해당 사용자의 읽음 상태 목록을 조회한다.
        // 3. 조회한 엔티티를 DTO 목록으로 변환하여 반환한다.
        return readStatusRepository.findAllByUser_Id(userId)
                .stream()
                .map(readStatusMapper::toDto)
                .toList();
    }

    // 읽음 상태 수정 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public ReadStatusDto update(
            UUID readStatusId, ReadStatusUpdateRequest request) {

        // 1. 수정 대상 읽음 상태를 조회한다.
        ReadStatus readStatus = find(readStatusId);

        // 2. 영속 상태의 엔티티에서 마지막 읽음 시각을 변경한다.
        // 변경 감지를 통해 트랜잭션 커밋 시 수정 사항이 반영된다.
        readStatus.updateLastReadAt(request.newLastReadAt());

        // 3. 수정된 읽음 상태를 DTO로 변환하여 반환한다.
        return readStatusMapper.toDto(readStatus);
    }

    // 읽음 상태 삭제 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public void delete(UUID id) {

        // 1. 삭제 대상 읽음 상태를 조회한다.
        ReadStatus readStatus = find(id);

        // 2. 조회한 영속 상태의 엔티티를 삭제한다.
        readStatusRepository.delete(readStatus);
    }
}
