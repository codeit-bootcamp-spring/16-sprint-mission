package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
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
    private final ReadStatusRepository readStatusRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChannelMapper channelMapper;

    @Override
    @Transactional
    public ChannelDto.Response createPublicChannel(ChannelDto.Request request) {
        Channel channel = channelMapper.toEntity(request);
        channel.setType(ChannelType.PUBLIC);
        return toDto(channelRepository.save(channel));
    }

    @Override
    @Transactional
    public ChannelDto.Response createPrivateChannel(List<UUID> participantIds) {
        if (participantIds == null || participantIds.isEmpty()
                || participantIds.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("유효한 참여자가 필요합니다.");
        }

        // 중복된 참여자는 한 번만 등록
        List<UUID> userIds = participantIds.stream().distinct().toList();
        List<User> users = userRepository.findAllById(userIds);
        if (users.size() != userIds.size()) {
            throw new NoSuchElementException("존재하지 않는 유저가 포함되어 있습니다.");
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
        return toDto(channel);
    }

    @Override
    @Transactional(readOnly = true)
    public Channel find(UUID channelId) {
        return channelRepository.findById(channelId)
                .orElseThrow(() -> new NoSuchElementException("해당 id의 채널은 존재하지 않음"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto.Response> findAllByUserId(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new NoSuchElementException("해당 id의 회원이 없음");
        }
        return toDtos(channelRepository.findAllByUserId(userId));
    }

    @Override
    @Transactional
    public ChannelDto.Response update(UUID channelId, ChannelDto.Request request) {
        Channel channel = find(channelId);

        if (channel.getType() == ChannelType.PRIVATE) {
            throw new IllegalStateException("PRIVATE 채널은 수정할 수 없음");
        }

        channel.update(request.getName(), request.getDescription());
        return toDto(channelRepository.save(channel));
    }

    @Override
    @Transactional // 메시지·첨부파일·채널 삭제를 한 번에 flush해야 함 (나눠지면 삭제된 메시지의 컬렉션이 남아 커밋 실패)
    public void delete(UUID channelId) {
        Channel channel = find(channelId);

        // 메시지를 JPA로 지워야 첨부파일도 orphanRemoval로 함께 삭제됨 (DB CASCADE로는 첨부파일이 남음, ReadStatus는 DB가 CASCADE로 삭제)
        messageRepository.deleteAll(messageRepository.findAllByChannelIdOrderByCreatedAtAsc(channelId));
        channelRepository.delete(channel);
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
