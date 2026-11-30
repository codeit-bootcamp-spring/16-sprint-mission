package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.channel.*;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.ChannelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@RequiredArgsConstructor
@Service
@Transactional
public class BasicChannelService implements ChannelService {
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final ReadStatusRepository readStatusRepository;
    private final MessageRepository messageRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final ChannelMapper mapper;

    @Override
    public ChannelDto createPublic(PublicChannelCreateRequest createRequest) {
        String name = createRequest.name();
        String description = createRequest.description();

        Channel channel = new Channel(name, description, ChannelType.PUBLIC);
        this.channelRepository.save(channel);

        return mapper.toDto(channel, null);
    }

    @Override
    public ChannelDto createPrivate(PrivateChannelCreateRequest createRequest) {
        List<UUID> userIds = createRequest.participantIds();
        Channel channel = new Channel(ChannelType.PRIVATE);
        List<UUID> distinctUserIds = new ArrayList<>(new LinkedHashSet<>(userIds));

        List<User> users = this.userRepository.findAllByIdIn(distinctUserIds);
        if (users.size() != distinctUserIds.size()) {
            throw new IllegalArgumentException("비공개 채널에 가입 될 사용자 중 존재하지 않는 사용자가 포함되어 있습니다.");
        }
        this.channelRepository.save(channel);

        users.forEach(user -> {
            this.readStatusRepository.save(new ReadStatus(user, channel));
        });

        return mapper.toDto(channel, null);
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto> findAllByUserId(UUID userId) {
        return this.channelRepository.findAllByUserId(userId)
                .stream()
                .map(channel -> {
                    Instant lastMessageAt = this.messageRepository.findTopByChannelIdOrderByCreatedAtDesc(channel.getId())
                            .map(BaseEntity::getCreatedAt)
                            .orElse(null);
                    return mapper.toDto(channel, lastMessageAt);
                })
                .toList();
    }

    @Override
    public ChannelDto update(UUID id, PublicChannelUpdateRequest updateRequest) {
        Channel channel = this.channelRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("수정할 채널이 존재하지 않습니다."));
        if (channel.getType() == ChannelType.PRIVATE) throw new IllegalArgumentException("비공개 채널은 수정할 수 없습니다.");

        String newName = updateRequest.newName();
        String newDescription = updateRequest.newDescription();

        channel.update(newName, newDescription);
        Instant lastMessageAt = this.messageRepository.findTopByChannelIdOrderByCreatedAtDesc(id)
                .map(BaseEntity::getCreatedAt)
                .orElse(null);
        return mapper.toDto(channel, lastMessageAt);
    }

    @Override
    public void delete(UUID id) {
        Channel channel = this.channelRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("삭제할 채널이 존재하지 않습니다."));

        this.messageRepository.deleteAll(this.messageRepository.findAllByChannelId(id));
        this.readStatusRepository.deleteAll(this.readStatusRepository.findAllByChannelId(id));
        this.channelRepository.delete(channel);
    }
}
