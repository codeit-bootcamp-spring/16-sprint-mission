package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.ChannelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicChannelService implements ChannelService {
    private final ChannelRepository channelRepository;
    private final ReadStatusRepository readStatusRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChannelMapper channelMapper;

    @Override
    @Transactional
    public ChannelDto.Response createPublicChannel(ChannelDto.PublicCreateRequest request) {
        log.debug("Public 채널 생성 시작: channelName={}", request.getName());
        Channel channel = channelMapper.toEntity(request);
        channel.setType(ChannelType.PUBLIC);
        ChannelDto.Response dto = toDto(channelRepository.save(channel));
        log.info("Public 채널 생성 완료: channelName={}, channelId={}", dto.getName(), dto.getId());
        return dto;
    }

    @Override
    @Transactional
    public ChannelDto.Response createPrivateChannel(List<UUID> participantIds) {
        log.debug("Private 채널 생성 시작: participantCount={}", participantIds.size());
        // 중복된 참여자는 한 번만 등록
        List<UUID> userIds = participantIds.stream().distinct().toList();
        List<User> users = userRepository.findAllById(userIds);
        if (users.size() != userIds.size()) {
            List<UUID> foundIds = users.stream().map(User::getId).toList();
            List<UUID> missingIds = userIds.stream().filter(id -> !foundIds.contains(id)).toList();
            throw new UserNotFoundException(Map.of("userIds", missingIds));
        }

        Channel channel = new Channel();
        channel.setType(ChannelType.PRIVATE);
        channelRepository.save(channel);

        for (User user : users) {
            ReadStatus readStatus = new ReadStatus();
            readStatus.setUser(user);
            readStatus.setChannel(channel);
            readStatusRepository.save(readStatus);
        }
        ChannelDto.Response dto = toDto(channel);
        log.info("Private 채널 생성 완료: channelId={}, participantCount={}", channel.getId(), users.size());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public Channel find(UUID channelId) {
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new ChannelNotFoundException(Map.of("channelId", channelId)));
        log.debug("채널 조회 완료: channelId={}", channelId);
        return channel;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto.Response> findAllByUserId(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(Map.of("userId", userId));
        }
        List<ChannelDto.Response> channels = toDtos(channelRepository.findAllByUserId(userId));
        log.debug("유저별 채널 조회 완료: userId={}, channelCount={}", userId, channels.size());
        return channels;
    }

    @Override
    @Transactional
    public ChannelDto.Response update(UUID channelId, ChannelDto.UpdateRequest request) {
        log.debug("채널 업데이트 시작: channelId={}", channelId);
        Channel channel = find(channelId);

        if (channel.getType() == ChannelType.PRIVATE) {
            throw new PrivateChannelUpdateException(Map.of("channelId", channelId));
        }

        channel.update(request.getNewName(), request.getNewDescription());
        ChannelDto.Response dto = toDto(channelRepository.save(channel));
        log.info("채널 업데이트 완료: channelId={}", channelId);
        return dto;
    }

    @Override
    @Transactional
    public void delete(UUID channelId) {
        log.debug("채널 삭제 시작: channelId={}", channelId);
        Channel channel = find(channelId);

        List<Message> messages = messageRepository.findAllByChannelIdOrderByCreatedAtAsc(channelId);
        messageRepository.deleteAll(messages);
        channelRepository.delete(channel);
        log.info("채널 삭제 완료: channelId={}, deletedMessageCount={}", channelId, messages.size());
    }

    private ChannelDto.Response toDto(Channel channel) {
        return toDtos(List.of(channel)).get(0);
    }

    // 채널마다 조회하지 않고, 참여자와 마지막 메시지 시각을 각각 한 번의 쿼리로 모아 온 뒤 채널 id로 나눠 붙임
    private List<ChannelDto.Response> toDtos(List<Channel> channels) {
        if (channels.isEmpty()) {
            return List.of();
        }
        List<UUID> channelIds = channels.stream().map(Channel::getId).toList();
        // 참여자 목록은 비공개 채널만 채움
        List<UUID> privateChannelIds = channels.stream()
                .filter(channel -> channel.getType() == ChannelType.PRIVATE)
                .map(Channel::getId)
                .toList();

        Map<UUID, List<User>> participantsByChannelId = privateChannelIds.isEmpty()
                ? Map.of()
                : readStatusRepository.findAllWithUserByChannelIdIn(privateChannelIds).stream()
                        .collect(Collectors.groupingBy(readStatus -> readStatus.getChannel().getId(),
                                Collectors.mapping(ReadStatus::getUser, Collectors.toList())));
        Map<UUID, Instant> lastMessageAtByChannelId = messageRepository.findLastMessageAtByChannelIdIn(channelIds).stream()
                .collect(Collectors.toMap(MessageRepository.ChannelLastMessageAt::getChannelId,
                        MessageRepository.ChannelLastMessageAt::getLastMessageAt));

        return channels.stream()
                .map(channel -> channelMapper.toDto(channel,
                        participantsByChannelId.getOrDefault(channel.getId(), List.of()),
                        lastMessageAtByChannelId.get(channel.getId())))
                .toList();
    }
}
