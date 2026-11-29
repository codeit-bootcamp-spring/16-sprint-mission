package com.sprint.mission.discodeit.service.jcf;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.exceptions.DuplicateResourceException;
import com.sprint.mission.discodeit.exceptions.ForbiddenOperationException;
import com.sprint.mission.discodeit.exceptions.ResourceNotFoundException;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.request.channels.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.request.channels.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.request.channels.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.service.ChannelService;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.type.ChannelType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class JCFChannelService implements ChannelService {

    private final List<Channel> data;
    private final UserRepository userRepository;
    private final ReadStatusRepository readStatusRepository;
    private final MessageRepository messageRepository;
    private final BinaryContentRepository binaryContentRepository;

    private final UserService userService;

    // 의존성 주입 및 데이터 저장소 초기화
    public JCFChannelService(UserRepository userRepository,
                             ReadStatusRepository readStatusRepository,
                             MessageRepository messageRepository,
                             BinaryContentRepository binaryContentRepository,
                             UserService userService) {

        this.data = new ArrayList<>();
        this.userRepository = userRepository;
        this.readStatusRepository = readStatusRepository;
        this.messageRepository = messageRepository;
        this.binaryContentRepository = binaryContentRepository;
        this.userService = userService;
    }

    // PUBLIC 채널 생성
    @Override
    public ChannelDto createPublicChannel(PublicChannelCreateRequest request) {
        boolean duplicated = data.stream()
                .anyMatch(channel ->
                        channel.getType() == ChannelType.PUBLIC
                                && channel.getName().equals(request.name()));

        if (duplicated) {
            throw new DuplicateResourceException("중복된 채널 이름입니다.");
        }

        Channel channel = new Channel(
                request.name(), request.description()
        );

        data.add(channel);
        return toDto(channel);
    }

    // PRIVATE 채널 생성
    @Override
    public ChannelDto createPrivateChannel(PrivateChannelCreateRequest request) {

        // 참여자 목록이 비어 있는지 확인
        if (request.participantIds() == null || request.participantIds().isEmpty()) {
            throw new IllegalArgumentException("참여자가 필요합니다.");
        }

        // 모든 참여자의 존재 여부 확인
        for (UUID userId : request.participantIds()) {
            if (userRepository.findByUserId(userId).isEmpty()) {
                throw new ResourceNotFoundException("존재하지 않는 사용자입니다.");
            }
        }

        // 검증 완료 후 PRIVATE 채널 생성
        Channel channel = new Channel(request.participantIds());
        data.add(channel);

        return toDto(channel);
    }

    @Override
    public ChannelDto readChannel(UUID id) {

        // 요청받은 ID와 일치하는 채널을 찾아 DTO로 반환한다.
        return toDto(findChannel(id));
    }

    @Override
    public List<ChannelDto> findAllByUserId(UUID userId) {

        // 사용자가 존재하는지 확인한다.
        userRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("사용자를 찾을 수 없습니다.")
                );

        return data.stream()
                .filter(channel ->
                        channel.getType() == ChannelType.PUBLIC
                                || channel.hasMember(userId))
                .map(this::toDto)
                .toList();
    }

    @Override
    public ChannelDto updateChannel(UUID channelId, PublicChannelUpdateRequest request) {

        // 수정할 채널 조회
        Channel targetChannel = findChannel(channelId);

        // PRIVATE 채널 수정 방지
        if (targetChannel.getType() == ChannelType.PRIVATE) {
            throw new IllegalArgumentException("PRIVATE 채널은 수정할 수 없습니다.");
        }

        // 수정할 채널 이름과 설명을 결정한다.
        String newChannelName = request.newName() != null
                ? request.newName() : targetChannel.getName();

        String newDescription = request.newDescription() != null
                ? request.newDescription() : targetChannel.getDescription();

        // 다른 PUBLIC 채널에서 동일한 이름을 사용하는지 확인
        boolean duplicated = data.stream()
                .filter(otherChannel -> otherChannel.getType() == ChannelType.PUBLIC)
                .anyMatch(otherChannel ->
                        !otherChannel.getId().equals(channelId)
                                && otherChannel.getName().equals(newChannelName));

        // 중복된 채널 이름이 있으면 예외를 발생시킨다.
        if (duplicated) {
            throw new DuplicateResourceException("중복된 채널 이름입니다.");
        }

        // 변경 사항이 있는지 확인한다.
        if (Objects.equals(targetChannel.getName(), newChannelName)
                && Objects.equals(targetChannel.getDescription(), newDescription)) {
            throw new IllegalArgumentException("기존 채널 이름과 내용에는 변경사항이 없습니다.");
        }

        // 채널 이름과 설명을 변경한다.
        targetChannel.changeName(newChannelName);
        targetChannel.changeDescription(newDescription);

        // sava() 호출하지 않는 이유는 JCF 메모리의 data 리스트에 객체를 직접 보관하기 때문이다.

        return toDto(targetChannel); // 수정한 채널을 DTO로 변환하여 반환한다.
    }

    // 채널 및 관련 데이터를 삭제
    @Override
    public void deleteChannel(UUID id) {
        Channel targetChannel = findChannel(id);

        // 해당 채널의 모든 메시지 조회
        List<Message> messages = messageRepository.findAllByChannelId(id);

        // 메시지에 연결된 첨부파일 ID 수집
        List<UUID> attachmentIds = messages.stream()
                .filter(message -> message.getAttachmentIds() != null)
                .flatMap(message -> message.getAttachmentIds().stream())
                .distinct()
                .toList();

        // 첨부파일 삭제
        attachmentIds.forEach(binaryContentRepository::deleteById);

        // 채널에 연결된 메시지와 읽음 상태를 삭제한 후 채널 삭제
        messageRepository.deleteByChannelId(id);
        readStatusRepository.deleteByChannelId(id);

        // 채널 삭제
        data.remove(targetChannel);
    }

    @Override
    public void joinChannel(UUID channelId, UUID userId) {
        Channel channel = findChannel(channelId);

        // 참여하려는 유저의 존재 여부 확인
        if (userRepository.findByUserId(userId).isEmpty()) {
            throw new ResourceNotFoundException("존재하지 않는 유저입니다.");
        }

        // PRIVATE 채널은 생성 당시 지정된 참여자만 입장 허용
        if (channel.getType() == ChannelType.PRIVATE
                && !channel.hasMember(userId)) {
            throw new ForbiddenOperationException("PRIVATE 채널의 참여자가 아닙니다.");
        }

        // 이미 참여 중인 사용자는 추가 작업 없이 종료
        if (channel.hasMember(userId)) {
            return;
        }

        // 채널에 사용자 추가
        channel.addMember(userId);

        // 기존 ReadStatus가 없는 경우 생성 및 저장
        if (readStatusRepository.findByUserIdAndChannelId(userId, channelId).isEmpty()) {
            readStatusRepository.save(
                    new ReadStatus(userId, channelId, Instant.now())
            );
        }
    }

    @Override
    public void leaveChannel(UUID channelId, UUID userId) {

        // 퇴장 요청자의 존재 여부 확인
        userRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("유저를 찾을 수 없습니다.")
                );

        Channel channel = findChannel(channelId);

        // 채널에서 유저를 제외하고 해당 유저의 읽음 상태 삭제
        channel.exitMember(userId);

        readStatusRepository.deleteByUserIdAndChannelId(userId, channelId);
    }

    @Override
    public boolean isMember(UUID channelId, UUID userId) {
        return findChannel(channelId).hasMember(userId);
    }

    // 전달받은 ID와 일치하는 실제 Channel 객체를 찾아 반환한다.
    private Channel findChannel(UUID id) {
        return data.stream()
                .filter(channel -> channel.getId().equals(id))
                .findFirst()
                .orElseThrow(() ->
                        new ResourceNotFoundException("채널을 찾을 수 없습니다."));
    }

    // 해당 채널의 가장 최근 메시지 시간 조회
    private Instant findLastMessageAt(UUID channelId) {
        return messageRepository.findAllByChannelId(channelId).stream()
                .map(Message::getCreatedAt)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    // Channel 객체를 ChannelDto로 변환한다.
    private ChannelDto toDto(Channel channel) {
        // PRIVATE 채널의 참여자 정보를 UserDto 목록으로 변환한다.
        List<UserDto> participants = channel.getType() == ChannelType.PRIVATE
                ? channel.getMemberIds().stream()
                .map(userService::readUser)
                .toList()
                : List.of();

        return new ChannelDto(
                channel.getId(),
                channel.getType(),
                channel.getName(),
                channel.getDescription(),
                participants,
                findLastMessageAt(channel.getId())
        );
    }
}