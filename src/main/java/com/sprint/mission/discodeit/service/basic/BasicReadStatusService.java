package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exceptions.ForbiddenOperationException;
import com.sprint.mission.discodeit.request.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.request.readstatus.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.exceptions.ResourceNotFoundException;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.service.ReadStatusService;
import com.sprint.mission.discodeit.type.ChannelType;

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

    // 읽음 상태 생성 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public ReadStatusDto create(ReadStatusCreateRequest request) {

        // 1. 사용자가 실제로 존재하는지 확인한다.
        User user = userRepository.findById(request.userId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "사용자를 찾을 수 없습니다."));

        // 2. 채널이 실제로 존재하는지 확인한다.
        Channel channel = channelRepository.findById(request.channelId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "채널을 찾을 수 없습니다."));

        // 3. 동일한 사용자와 채널의 읽음 상태가 존재하는지 확인한다.
        readStatusRepository.findByUser_IdAndChannel_Id(
                user.getId(), channel.getId()
        ).ifPresent(readStatus -> {
            throw new IllegalArgumentException(
                    "이미 존재하는 읽음 상태입니다.");
        });

        // 4. PRIVATE 채널의 읽음 상태를 임의로 생성하지 못하도록 제한한다.
        // PRIVATE 채널의 읽음 상태는 채널 생성 과정에서 함께 생성된다.
        if (channel.getType() == ChannelType.PRIVATE) {
            throw new ForbiddenOperationException(
                    "비공개 채널의 읽음 상태를 생성할 수 없습니다.");
        }

        // 5. 사용자와 채널 엔티티를 전달하여 읽음 상태를 생성한다.
        ReadStatus readStatus = new ReadStatus(
                user,
                channel,
                Instant.now()
        );

        // 6. 생성한 읽음 상태를 저장하고 DTO로 변환하여 반환한다.
        ReadStatus savedReadStatus =
                readStatusRepository.save(readStatus);

        return toDto(savedReadStatus);
    }

    // 읽음 상태 단건 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public ReadStatus find(UUID id) {
        return readStatusRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "읽음 상태를 찾을 수 없습니다."));
    }

    // 특정 사용자의 읽음 상태 목록을 읽기 전용 트랜잭션으로 조회한다.
    @Transactional(readOnly = true)
    @Override
    public List<ReadStatusDto> findAllByUserId(UUID userId) {

        // 1. 사용자가 실제로 존재하는지 확인한다.
        userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "사용자를 찾을 수 없습니다."));

        // 2. 해당 사용자의 읽음 상태 목록을 조회한다.
        // 3. 조회한 엔티티를 DTO 목록으로 변환하여 반환한다.
        return readStatusRepository.findAllByUser_Id(userId)
                .stream()
                .map(this::toDto)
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
        readStatus.updateLastReadAt(request.newLastReadAt());

        // 3. 변경 감지를 통해 수정 사항을 데이터베이스에 반영한다.
        // 수정 시각(updatedAt)이 갱신된 후 DTO로 변환하기 위해 flush한다.
        readStatusRepository.flush();

        // 4. 수정된 읽음 상태를 DTO로 변환하여 반환한다.
        return toDto(readStatus);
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

    // ReadStatus Entity를 ReadStatusDto로 변환
    private ReadStatusDto toDto(ReadStatus readStatus) {
        return new ReadStatusDto(
                readStatus.getId(),
                readStatus.getCreatedAt(),
                readStatus.getUpdatedAt(),
                readStatus.getUser().getId(),
                readStatus.getChannel().getId(),
                readStatus.getLastReadAt()
        );
    }
}