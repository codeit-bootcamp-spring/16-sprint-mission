package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.channel.*;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.InvalidChannelUpdateRequestException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelModificationNotAllowedException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.ChannelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BasicChannelService implements ChannelService {
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final ReadStatusRepository readStatusRepository;
    private final ChannelMapper channelMapper;
    private final UserMapper userMapper;

    private ChannelDto buildChannelDto(Channel channel) {
        List<UserDto> participants = this.readStatusRepository
                .findAllByChannelId(channel.getId()).stream()
                .map(readStatus -> this.userMapper.toDto(readStatus.getUser()))
                .toList();

        Instant lastMessageAt = this.findLastMessageAt(channel.getId());

        return this.channelMapper.toDto(
                channel,
                participants,
                lastMessageAt
        );
    }

    @Override
    @Transactional
    public ChannelDto createPublicChannel(PublicChannelCreateRequest request) {
        Channel publicChannel = new Channel(request);
        publicChannel = this.channelRepository.save(publicChannel);

        // return this.channelMapper.toDto(publicChannel);
        return this.buildChannelDto(publicChannel);
    }

    @Override
    @Transactional
    public ChannelDto createPrivateChannel(PrivateChannelCreateRequest request) {
        Channel privateChannel = new Channel(request);
        Channel privateChannelPersisted = this.channelRepository.save(privateChannel);

        /*
        List<ReadStatus> readStatusList = request.participantIds().stream()
                .distinct()
                .map(userId -> {
                    User user = this.userRepository.findById(userId)
                            .orElseThrow(() -> new UserNotFoundException(
                                    "ID가 " + userId + "인 사용자를 찾을 수 없습니다."
                            ));
                    return new ReadStatus(user, privateChannelPersisted);
                })
                .toList();
         */
        // 중복되는 User의 ID값을 받을 수 있기 때문에 중복을 제거합니다.
        List<UUID> participantIds = request.participantIds().stream()
                .distinct()
                .toList();

        // User 목록을 일괄 조회하는 방식으로 SQL 쿼리 수를 줄입니다.
        List<User> users = this.userRepository.findAllByIdIn(participantIds);
        List<ReadStatus> readStatuses = new ArrayList<>();

        if (users.size() != participantIds.size()) {
            throw new UserNotFoundException("요청한 참여자 중 존재하지 않는 사용자가 있습니다.");
        }

        for (User user : users) {
            ReadStatus readStatus = new ReadStatus(user, privateChannelPersisted);
            readStatuses.add(readStatus);
        }

        this.readStatusRepository.saveAll(readStatuses);

        // return this.channelMapper.toDto(privateChannelPersisted);
        return this.buildChannelDto(privateChannelPersisted);
    }

    private Instant findLastMessageAt(UUID channelId) {
        return this.messageRepository
                .findFirstByChannelIdOrderByCreatedAtDesc(channelId)
                .map(Message::getCreatedAt)
                .orElse(null);
    }

    private List<UUID> findParticipantIds(UUID channelId) {
        return this.readStatusRepository.findAllByChannelId(channelId).stream()
                .map(r -> r.getUser().getId())
                .toList();
    }

    private Channel findChannelEntity(UUID channelId) {
        return this.channelRepository.findById(channelId)
                .orElseThrow(() ->
                        new ChannelNotFoundException(
                                "ID가 " + channelId + "인 채널을 찾을 수 없습니다."
                        ));
    }

    /*
    @Override
    @Transactional(readOnly = true)
    public ChannelDtos findAllByUserId(UUID userId) {
        if (!this.userRepository.existsById(userId)) {
            throw new UserNotFoundException(
                    "ID가 " + userId + "인 사용자를 찾을 수 없습니다."
            );
        }

        List<ReadStatus> readStatusesByUserId =
                this.readStatusRepository.findAllByUserId(userId);

        Set<UUID> channelIdsByUserId = readStatusesByUserId.stream()
                .map(r -> r.getChannel().getId())
                .collect(Collectors.toSet());

        List<ChannelDto> privateChannelResponses =
                this.channelRepository.findAll().stream()
                        .filter(c -> c.getType() == ChannelType.PRIVATE
                        && channelIdsByUserId.contains(c.getId()))
                        .map(this.channelMapper::toDto)
                        .distinct()
                        .collect(Collectors.toCollection(ArrayList::new));

        List<ChannelDto> publicChannelResponses = this.channelRepository.findAll().stream()
                .filter(c -> c.getType() == ChannelType.PUBLIC)
                .distinct()
                .map(this.channelMapper::toDto)
                .distinct()
                .toList();

        privateChannelResponses.addAll(publicChannelResponses);

        return new ChannelDtos(privateChannelResponses);
    }
     */

    @Override
    @Transactional(readOnly = true)
    /*
    N+1 문제를 방지하려면, 서비스 레이어의 메서드에서 여러 리파짓터리를 사용해서
    여러 데이터를 불러온다음 그걸 조합하고 필터링(결국 가공)해서 컨트롤러로 보내는방법이 있습니다.
     */
    public ChannelDtos findAllByUserId(UUID userId) {
        if (!this.userRepository.existsById(userId)) {
            throw new UserNotFoundException(
                    "ID가 " + userId + "인 사용자를 찾을 수 없습니다."
            );
        }

        List<Channel> channels = this.channelRepository.findVisibleChannelsByUserId(userId);
        if (channels.isEmpty()) {
            return new ChannelDtos(List.of());
        }

        List<UUID> channelIds = channels.stream()
                .map(Channel::getId)
                .toList();

        List<Object[]> participantRows =
                this.readStatusRepository.findParticipantsByChannelIds(channelIds);

        Set<UUID> participantIds = participantRows.stream()
                .map(row -> (UUID) row[1])
                .collect(Collectors.toSet());

        Map<UUID, UserDto> participantsById = participantIds.isEmpty()
                ? Map.of()
                : this.userRepository.findAllByIdIn(participantIds).stream()
                .collect(Collectors.toMap(User::getId, this.userMapper::toDto));

        Map<UUID, List<UserDto>> participantsByChannelId = new HashMap<>();
        for (Object[] row : participantRows) {
            UUID channelId = (UUID) row[0];
            UserDto participant = participantsById.get((UUID) row[1]);

            if (participant != null) {
                participantsByChannelId.computeIfAbsent(channelId, id -> new ArrayList<>())
                        .add(participant);
            }
        }

        Map<UUID, Instant> lastMessageAtByChannelId = new HashMap<>();
        for (Object[] row : this.messageRepository.findLastMessageAtByChannelIds(channelIds)) {
            lastMessageAtByChannelId.put((UUID) row[0], (Instant) row[1]);
        }

        List<ChannelDto> channelDtos = channels.stream()
                .map(channel -> this.channelMapper.toDto(
                        channel,
                        participantsByChannelId.getOrDefault(channel.getId(), List.of()),
                        lastMessageAtByChannelId.get(channel.getId())
                ))
                .toList();

        return new ChannelDtos(channelDtos);
    }

    @Override
    @Transactional
    public ChannelDto update(UUID channelId, ChannelUpdateRequest request) {
        if (request.newName() != null && request.newName().isBlank()) {
            throw new InvalidChannelUpdateRequestException(
                    "채널 이름은 공백으로만 구성할 수 없습니다."
            );
        }

        Channel channel = this.findChannelEntity(channelId);

        if (channel.getType() == ChannelType.PRIVATE) {
            throw new PrivateChannelModificationNotAllowedException(
                    "프라이빗 채널은 수정할 수 없습니다."
            );
        }

        channel.update(request.newName(), request.newDescription());

        this.channelRepository.flush();

        // return this.channelMapper.toDto(channel);
        return this.buildChannelDto(channel);
    }

    /*
    실제 서비스에서 메시지가 수십만~수백만 개 쌓인 채널이라면,
    한 트랜잭션에서 전부 삭제하기보다 채널을 먼저 삭제 상태로 표시하고
    백그라운드에서 데이터를 일정량씩 나누어 삭제하는 방식도 고려할 수 있습니다.
     */
    @Override
    @Transactional
    public void delete(UUID channelId) {
        this.findChannelEntity(channelId);

        this.messageRepository.deleteAllByChannelId(channelId);

        this.channelRepository.deleteById(channelId);
    }
}
