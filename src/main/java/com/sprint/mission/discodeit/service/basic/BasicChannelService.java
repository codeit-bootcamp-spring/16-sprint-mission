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

@Service
@RequiredArgsConstructor
public class BasicChannelService implements ChannelService {
    private final ChannelRepository channelRepository;
    private final ReadStatusRepository readStatusRepository;
    private final MessageRepository messageRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final UserRepository userRepository;
    private final ChannelMapper channelMapper;

    @Override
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
    public Channel find(UUID channelId) {
        return channelRepository.findById(channelId)
                .orElseThrow(() -> new NoSuchElementException("해당 id의 채널은 존재하지 않음"));
    }

    @Override
    public List<ChannelDto.Response> findAllByUserId(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new NoSuchElementException("해당 id의 회원이 없음");
        }
        return channelRepository.findAllByUserId(userId).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public ChannelDto.Response update(UUID channelId, ChannelDto.Request request) {
        Channel channel = find(channelId);

        if (channel.getType() == ChannelType.PRIVATE) {
            throw new IllegalStateException("PRIVATE 채널은 수정할 수 없음");
        }

        channel.update(request.getName(), request.getDescription());
        return toDto(channelRepository.save(channel));
    }

    @Override
    @Transactional
    public void delete(UUID channelId) {
        Channel channel = find(channelId);

        // 메시지 → 첨부파일 → 채널 순으로 지워야 FK 위반이 없고 첨부파일도 남지 않음 (ReadStatus는 DB가 CASCADE로 삭제)
        List<Message> messages = messageRepository.findAllByChannelIdOrderByCreatedAtAsc(channelId);
        List<BinaryContent> attachments = messages.stream()
                .flatMap(message -> message.getAttachments().stream())
                .toList();

        messageRepository.deleteAll(messages);
        binaryContentRepository.deleteAll(attachments);
        channelRepository.delete(channel);
    }

    private ChannelDto.Response toDto(Channel channel) {
        // 참여자 목록은 비공개 채널만 채움
        List<User> participants = channel.getType() == ChannelType.PRIVATE
                ? readStatusRepository.findAllByChannelId(channel.getId()).stream()
                        .map(ReadStatus::getUser)
                        .toList()
                : List.of();
        Instant lastMessageAt = messageRepository.findFirstByChannelIdOrderByCreatedAtDesc(channel.getId())
                .map(Message::getCreatedAt)
                .orElse(null);
        return channelMapper.toDto(channel, participants, lastMessageAt);
    }
}
