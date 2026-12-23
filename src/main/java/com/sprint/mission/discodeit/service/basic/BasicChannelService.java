package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.channel.ChannelNameRequiredException;
import com.sprint.mission.discodeit.exception.channel.ChannelParticipantsRequiredException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.DuplicateChannelException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelJoinException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.exception.user.ReferencedUserNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.request.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.service.ChannelService;
import com.sprint.mission.discodeit.entity.type.ChannelType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service // 해당 클래스를 Spring의 Service 계층 Bean으로 등록하여, Spring IoC 컨테이너가 관리하도록 한다.
@RequiredArgsConstructor // final 필드와 @NonNull 필드를 매개변수로 받는 생성자를 Lombok이 자동으로 생성하도록 한다.
public class BasicChannelService implements ChannelService {

    // 채널 및 관련 데이터 관리를 담당하는 Repository
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final ReadStatusRepository readStatusRepository;

    // 채널 정보의 DTO 변환을 담당하는 Mapper
    private final ChannelMapper channelMapper;

    // 채널 참여자의 DTO 변환을 담당하는 Mapper
    private final UserMapper userMapper;

    // PUBLIC 채널 생성
    @Transactional
    @Override
    public ChannelDto createPublicChannel(PublicChannelCreateRequest request) {

        // 1. PUBLIC 채널 이름 중복 검사
        if (channelRepository.existsByTypeAndName(
                ChannelType.PUBLIC, request.name())) {

            log.debug("공개 채널 생성 거절: 채널 이름 중복");
            throw new DuplicateChannelException();
        }

        // 2. PUBLIC 채널 생성
        Channel channel = new Channel(
                request.name(),
                request.description()
        );

        // 3. 생성한 채널을 저장한다.
        Channel savedChannel = channelRepository.save(channel);

        // Mapper를 통해 저장된 PUBLIC 채널을 DTO로 변환하여 반환한다.
        ChannelDto result = channelMapper.toDto(
                savedChannel,
                List.of(),
                null
        );
        log.info("공개 채널 생성 처리 완료: channelId={}", result.id());
        return result;
    }

    // PRIVATE 채널 생성
    @Transactional
    @Override
    public ChannelDto createPrivateChannel(PrivateChannelCreateRequest request) {

        List<UUID> participantIds = request.participantIds();

        // 1. 참여자 목록 유효성 검사
        if (participantIds == null || participantIds.isEmpty()) {
            log.debug("비공개 채널 생성 거절: 참여자 목록 비어 있음");
            throw new ChannelParticipantsRequiredException();
        }

        // 2. 한 사용자에게 읽음 상태가 중복 생성되지 않도록 ID 중복을 제거한다.
        // 존재하지 않는 참여자가 있으면 채널을 저장하기 전에 생성을 중단한다.
        List<User> participants;
        try {
            participants = participantIds.stream()
                    .distinct()
                    .map(this::findUser)
                    .toList();
        } catch (UserNotFoundException e) {
            log.debug("비공개 채널 생성 거절: 찾을 수 없는 참여자");
            throw e;
        }

        // 3. PRIVATE 채널을 생성하고 저장한다.
        Channel channel = Channel.createPrivateChannel();
        Channel savedChannel = channelRepository.save(channel);

        // 4. 반복문 밖에서 시각을 한 번만 구해 모든 참여자에게 같은 초기 읽음 시각을 적용한다.
        Instant lastReadAt = Instant.now();

        // 5. 각 참여자의 ReadStatus를 생성하여 참여 관계를 설정한다.
        for (User participant : participants) {

            ReadStatus readStatus = new ReadStatus(
                    participant,
                    savedChannel,
                    lastReadAt
            );

            readStatusRepository.save(readStatus);
        }

        // 기존에 조회한 참여자 엔티티를 DTO로 변환한다.
        List<UserDto> participantsDto = participants.stream()
                .map(userMapper::toDto)
                .toList();

        // 생성한 PRIVATE 채널을 DTO로 변환하여 반환한다.
        ChannelDto result = channelMapper.toDto(
                savedChannel,
                participantsDto,
                null
        );
        log.info("비공개 채널 생성 처리 완료: channelId={}, participantCount={}",
                result.id(), participants.size());
        return result;
    }

    // 채널 단건 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public ChannelDto readChannel(UUID id) {

        // 1. 채널 엔티티를 조회한다.
        Channel channel = findChannel(id);

        // 2. 채널 참여자 정보를 조회한다.
        List<UserDto> participants = findParticipants(channel);

        // 3. 가장 최근 메시지 생성 시각을 조회한다.
        Instant lastMessageAt = findLastMessageAt(channel.getId());

        // 4. 조회한 정보를 DTO로 변환하여 반환한다.
        return channelMapper.toDto(
                channel,
                participants,
                lastMessageAt
        );
    }

    // 특정 사용자가 조회할 수 있는 채널 목록을 조회한다.
    @Transactional(readOnly = true)
    @Override
    public List<ChannelDto> findAllByUserId(UUID userId) {

        // 1. 엔티티를 조회하지 않고 사용자의 존재 여부만 확인한다.
        if (!userRepository.existsById(userId)) {
            throw new ReferencedUserNotFoundException(userId);
        }

        // 2. 모든 PUBLIC 채널을 조회한다.
        List<Channel> publicChannels =
                channelRepository.findAllByType(ChannelType.PUBLIC);

        // 3. Fetch Join을 통해 사용자가 참여 중인 채널을 함께 조회한다.
        // 연관 채널의 지연 로딩으로 인한 N+1 문제를 방지한다.
        List<Channel> privateChannels =
                readStatusRepository.findAllByUserIdWithChannel(userId)
                        .stream()
                        .map(ReadStatus::getChannel)
                        .filter(channel ->
                                channel.getType() == ChannelType.PRIVATE)
                        .toList();

        // 4. PUBLIC 채널과 PRIVATE 채널을 하나의 목록으로 합친다.
        List<Channel> channels = Stream.concat(
                        publicChannels.stream(),
                        privateChannels.stream()
                )
                .toList();

        // 조회할 채널이 없다면 불필요한 쿼리를 실행하지 않는다.
        if (channels.isEmpty()) {
            return List.of();
        }

        // 5. 최근 메시지 시각을 일괄 조회하기 위한 채널 ID 목록을 추출한다.
        List<UUID> channelIds = channels.stream()
                .map(Channel::getId)
                .toList();

        // 6. 채널별 최근 메시지 생성 시각을 한 번에 조회한다.
        // 채널 ID를 Key, 최근 메시지 생성 시각을 Value로 저장한다.
        Map<UUID, Instant> lastMessageAtMap = new HashMap<>();

        for (Object[] row :
                messageRepository.findLastMessageAtByChannelIds(channelIds)) {

            UUID channelId = (UUID) row[0];
            Instant lastMessageAt = (Instant) row[1];

            lastMessageAtMap.put(channelId, lastMessageAt);
        }

        // 7. PRIVATE 채널의 참여자를 일괄 조회하기 위한 ID 목록을 추출한다.
        List<UUID> privateChannelIds = privateChannels.stream()
                .map(Channel::getId)
                .toList();

        // 채널 ID를 Key, 참여자 DTO 목록을 Value로 저장한다.
        Map<UUID, List<UserDto>> participantsMap = new HashMap<>();

        // 8. PRIVATE 채널이 존재하는 경우 참여자 정보를 한 번에 조회한다.
        if (!privateChannelIds.isEmpty()) {

            List<ReadStatus> readStatuses =
                    readStatusRepository.findAllByChannelIdsWithUser(
                            privateChannelIds
                    );

            // 조회한 참여자 정보를 채널 ID별로 분류하여 저장한다.
            for (ReadStatus readStatus : readStatuses) {

                UUID channelId = readStatus.getChannel().getId();

                UserDto participant =
                        userMapper.toDto(readStatus.getUser());

                participantsMap
                        .computeIfAbsent(
                                channelId, key -> new ArrayList<>()
                        )
                        .add(participant);
            }
        }

        // 9. 미리 조회한 참여자와 최근 메시지 시각을 Mapper에 전달한다.
        // 채널별 Repository 반복 호출을 제거하여 N+1 문제를 방지한다.
        return channels.stream()
                .map(channel -> channelMapper.toDto(
                        channel,
                        participantsMap.getOrDefault(
                                channel.getId(), List.of()
                        ),
                        lastMessageAtMap.get(channel.getId())
                ))
                .toList();
    }

    // PUBLIC 채널 수정 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public ChannelDto updateChannel(
            UUID channelId, PublicChannelUpdateRequest request) {

        // 1. 수정 대상 채널 조회
        Channel targetChannel;
        try {
            targetChannel = findChannel(channelId);
        } catch (ChannelNotFoundException e) {
            log.debug("채널 수정 거절: 찾을 수 없는 채널, channelId={}", channelId);
            throw e;
        }

        // 2. PRIVATE 채널 수정을 제한한다.
        if (targetChannel.getType() == ChannelType.PRIVATE) {
            log.debug("채널 수정 거절: 비공개 채널, channelId={}", channelId);
            throw new PrivateChannelUpdateException(channelId);
        }

        // 3. 수정할 채널 이름과 설명을 결정한다.
        String newChannelName = request.newName() != null
                ? request.newName()
                : targetChannel.getName();

        String newDescription = request.newDescription() != null
                ? request.newDescription()
                : targetChannel.getDescription();

        // 4. 수정 대상 채널을 제외하고 이름 중복 여부를 검사한다.
        if (channelRepository.existsByTypeAndNameAndIdNot(
                ChannelType.PUBLIC,
                newChannelName,
                channelId)) {

            log.debug("채널 수정 거절: 채널 이름 중복, channelId={}", channelId);
            throw new DuplicateChannelException();
        }

        // 5. 채널 정보가 그대로여도 새 메시지가 있을 수 있어 최근 메시지 시각은 다시 조회한다.
        if (Objects.equals(targetChannel.getName(), newChannelName)
                && Objects.equals(
                targetChannel.getDescription(), newDescription)) {

            log.debug("채널 수정 생략: 변경 사항 없음, channelId={}", channelId);
            return channelMapper.toDto(
                    targetChannel,
                    List.of(),
                    findLastMessageAt(targetChannel.getId())
            );
        }

        // 6. 영속 상태의 채널 엔티티 정보를 변경한다.
        try {
            targetChannel.changeName(newChannelName);
        } catch (ChannelNameRequiredException e) {
            log.debug("채널 수정 거절: 유효하지 않은 채널 이름, channelId={}", channelId);
            throw e;
        }
        targetChannel.changeDescription(newDescription);

        // 7. 변경 감지를 활용하므로 별도의 save()를 호출하지 않는다.
        // 최근 메시지 생성 시각을 조회한 후 DTO로 변환하여 반환한다.
        ChannelDto result = channelMapper.toDto(
                targetChannel,
                List.of(),
                findLastMessageAt(targetChannel.getId())
        );
        log.info("채널 수정 처리 완료: channelId={}", result.id());
        return result;
    }

    // 채널 삭제 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public void deleteChannel(UUID id) {

        // 1. 삭제 대상 채널을 조회한다.
        Channel channel;
        try {
            channel = findChannel(id);
        } catch (ChannelNotFoundException e) {
            log.debug("채널 삭제 거절: 찾을 수 없는 채널, channelId={}", id);
            throw e;
        }

        // 2. 해당 채널의 모든 메시지를 삭제한다.
        // 메시지에 연결된 첨부파일의 메타 정보도 영속성 전이를 통해 함께 삭제된다.
        // 실제 파일 삭제는 EntityListener가 커밋 후 실행하도록 예약해 롤백 시 파일을 보존한다.
        messageRepository.deleteByChannel_Id(id);

        // 3. 채널에 연결된 읽음 상태를 삭제한다.
        readStatusRepository.deleteByChannel_Id(id);

        // 4. 채널 삭제 전에 연관 데이터의 삭제를 DB에 반영한다.
        channelRepository.flush();

        // 5. 조회한 채널 엔티티를 삭제한다.
        channelRepository.delete(channel);
        log.info("채널 삭제 처리 완료: channelId={}", id);
    }

    // 채널 참여 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public void joinChannel(UUID channelId, UUID userId) {

        // 1. 참여하려는 사용자와 채널을 조회한다.
        User user = findUser(userId);
        Channel channel = findChannel(channelId);

        // 2. 사용자가 이미 채널에 참여 중인지 확인한다.
        boolean alreadyMember =
                readStatusRepository.findByUser_IdAndChannel_Id(
                        userId, channelId).isPresent();

        // 3. PRIVATE 채널은 기존 참여자만 접근할 수 있다.
        if (channel.getType() == ChannelType.PRIVATE
                && !alreadyMember) {

            throw new PrivateChannelJoinException(channelId);
        }

        // 4. 이미 참여 중인 사용자는 별도 처리하지 않는다.
        if (alreadyMember) {
            return;
        }

        // 5. ReadStatus를 생성하여 채널 참여 관계를 설정한다.
        ReadStatus readStatus = new ReadStatus(
                user,
                channel,
                Instant.now()
        );

        readStatusRepository.save(readStatus);
    }

    // 채널 탈퇴 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public void leaveChannel(UUID channelId, UUID userId) {

        // 1. 탈퇴하려는 사용자와 채널의 존재 여부를 확인한다.
        findUser(userId);
        findChannel(channelId);

        // 2. 해당 사용자의 ReadStatus를 삭제하여 참여 관계를 제거한다.
        readStatusRepository.deleteByUser_IdAndChannel_Id(
                userId, channelId);
    }

    // 채널 참여 여부를 읽기 전용 트랜잭션으로 확인한다.
    @Transactional(readOnly = true)
    @Override
    public boolean isMember(UUID channelId, UUID userId) {

        // 1. 채널의 존재 여부를 확인한다.
        findChannel(channelId);

        // 2. 사용자와 채널에 해당하는 ReadStatus의 존재 여부를 반환한다.
        return readStatusRepository
                .findByUser_IdAndChannel_Id(userId, channelId)
                .isPresent();
    }

    // ID에 해당하는 User 엔티티를 조회한다.
    private User findUser(UUID id) {

        return userRepository.findById(id)
                .orElseThrow(() ->
                        new UserNotFoundException(id));
    }

    // ID에 해당하는 Channel 객체를 조회한다.
    private Channel findChannel(UUID id) {
        return channelRepository.findById(id)
                .orElseThrow(
                        () -> new ChannelNotFoundException(id));
    }

    // PRIVATE 채널의 참여자 정보를 조회하여 DTO 목록으로 변환한다.
    private List<UserDto> findParticipants(Channel channel) {

        return channel.getType() == ChannelType.PRIVATE
                ? readStatusRepository
                .findAllByChannel_Id(channel.getId())
                .stream()
                .map(ReadStatus::getUser)
                .map(userMapper::toDto)
                .toList()
                : List.of();
    }

    // 메시지 엔티티 전체를 불러오지 않고 MAX(createdAt)으로 최근 시각만 조회한다.
    // 메시지가 없는 채널은 null을 그대로 Mapper에 전달한다.
    private Instant findLastMessageAt(UUID channelId) {

        return messageRepository
                .findLastMessageAtByChannelId(channelId);
    }
}
