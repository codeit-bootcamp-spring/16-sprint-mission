package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.PrivateChannelRequest;
import com.sprint.mission.discodeit.dto.PublicChannelRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ConflictException;
import com.sprint.mission.discodeit.exception.InvalidRequestException;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ChannelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicChannelService implements ChannelService {

    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final ReadStatusRepository readStatusRepository;

    @Override
    @Transactional
    public Channel createPublic(PublicChannelRequest request) {
        if (channelRepository.existsByTypeAndName(ChannelType.PUBLIC, request.name())) {
            throw new ConflictException("사용 중인 채널명");
        }

        Channel channel = new Channel(ChannelType.PUBLIC, request.name(), request.description());
        return channelRepository.save(channel);
    }

    @Override
    @Transactional
    public Channel createPrivate(PrivateChannelRequest request) {
        List<User> participants = new ArrayList<>();

        for (UUID userId : new LinkedHashSet<>(request.participantIds())) {
            User user = userRepository.findById(userId).orElseThrow(() ->
                    new ResourceNotFoundException("유저를 찾을 수 없음"));
            participants.add(user);
        }

        Channel channel = channelRepository.save(new Channel(ChannelType.PRIVATE, null, null));

        for (User user : participants) {
            ReadStatus readStatus = new ReadStatus(user, channel, Instant.now());
            readStatusRepository.save(readStatus);
        }

        return channel;
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto findById(UUID id) {
        List<UUID> userIds = new ArrayList<>();
        Channel channel = channelRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("채널을 찾을 수 없음"));

        Instant lastMessageAt = messageRepository.findFirstByChannel_IdOrderByCreatedAtDesc(id)
                .map(Message::getCreatedAt)
                .orElse(null);

        if (channel.getType() == ChannelType.PRIVATE) {
            for (ReadStatus readStatus : readStatusRepository.findAllByChannel_Id(id)) {
                userIds.add(readStatus.getUserId());
            }
        }

        return new ChannelDto(channel.getId(), channel.getType(), channel.getName(),
                channel.getDescription(), lastMessageAt, userIds);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto> findAllByUserId(UUID userId) {
        List<ChannelDto> channelDtos = new ArrayList<>();
        List<ReadStatus> readStatuses = readStatusRepository.findAllByUser_Id(userId);

        for (Channel channel : channelRepository.findAll()) {
            boolean joined = readStatuses.stream()
                    .anyMatch(status -> status.getChannelId().equals(channel.getId()));

            if (channel.getType() == ChannelType.PUBLIC || joined) {
                ChannelDto channelDto = findById(channel.getId());
                channelDtos.add(channelDto);
            }
        }

        return channelDtos;
    }

    @Override
    @Transactional
    public Channel update(ChannelUpdateRequest request) {
        Channel channel = channelRepository.findById(request.channelId()).orElseThrow(() ->
                new ResourceNotFoundException("채널을 찾을 수 없음"));

        if (channel.getType() == ChannelType.PRIVATE) {
            throw new InvalidRequestException("PRIVATE 채널은 수정할 수 없음");
        }

        if (request.newName() != null
                && channelRepository.existsByTypeAndNameAndIdNot(
                ChannelType.PUBLIC, request.newName(), request.channelId())) {
            throw new ConflictException("사용 중인 채널명");
        }

        channel.update(request.newName(), request.newDescription());
        return channel;
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Channel channel = channelRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("채널을 찾을 수 없음"));

        messageRepository.findAllByChannel_Id(id).forEach(messageRepository::delete);
        channelRepository.delete(channel);
    }

    @Override
    @Transactional
    public void join(UUID channelId, UUID userId) {
        Channel channel = channelRepository.findById(channelId).orElseThrow(() ->
                new ResourceNotFoundException("채널을 찾을 수 없음"));

        User user = userRepository.findById(userId).orElseThrow(() ->
                new ResourceNotFoundException("유저를 찾을 수 없음"));

        if (readStatusRepository.existsByUser_IdAndChannel_Id(userId, channelId)) {
            throw new ConflictException("이미 참여한 채널입니다");
        }

        ReadStatus readStatus = new ReadStatus(user, channel, Instant.now());
        readStatusRepository.save(readStatus);
    }
}