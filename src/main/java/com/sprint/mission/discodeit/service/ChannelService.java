package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.response.ChannelDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChannelService {
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final ReadStatusRepository readStatusRepository;
    private final ChannelMapper mapper;

    @Transactional
    public ChannelDto createPublic(PublicChannelCreateRequest request) {
        if (request == null || request.name() == null || request.name().isBlank() ||
                request.name().length() > 100) {
            throw new IllegalArgumentException("채널 이름이 올바르지 않습니다.");
        }
        checkPublicDuplicate(request.name().trim(), null);
        Channel channel = channelRepository.save(new Channel(ChannelType.PUBLIC,
                request.name().trim(), request.description()));
        return mapper.toDto(channel);
    }

    @Transactional
    public ChannelDto createPrivate(PrivateChannelCreateRequest request) {
        if (request == null || request.participantIds() == null || request.participantIds().isEmpty() ||
                request.participantIds().contains(null)) {
            throw new IllegalArgumentException("참여자 ID가 필요합니다.");
        }
        Channel channel = channelRepository.save(new Channel(ChannelType.PRIVATE, null, null));
        for (UUID id : request.participantIds().stream().distinct().toList()) {
            User user = userRepository.findById(id).orElseThrow(() ->
                    new ResourceNotFoundException("사용자를 찾을 수 없습니다."));
            readStatusRepository.save(new ReadStatus(user, channel, Instant.now()));
        }
        return mapper.toDto(channel);
    }

    @Transactional(readOnly = true)
    public List<ChannelDto> findAll(UUID userId) {
        if (userId == null || !userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("사용자를 찾을 수 없습니다.");
        }
        return channelRepository.findAccessible(userId, ChannelType.PUBLIC)
                .stream().map(mapper::toDto).toList();
    }

    @Transactional
    public ChannelDto update(UUID id, PublicChannelUpdateRequest request) {
        if (request == null) throw new IllegalArgumentException("채널 수정 정보가 필요합니다.");
        Channel channel = requireChannel(id);
        if (channel.getType() == ChannelType.PRIVATE) {
            throw new IllegalArgumentException("PRIVATE 채널은 수정할 수 없습니다.");
        }
        String name = request.newName() == null ? channel.getName() : request.newName().trim();
        String description = request.newDescription() == null ? channel.getDescription() : request.newDescription();
        if (name == null || name.isBlank() || name.length() > 100) {
            throw new IllegalArgumentException("채널 이름이 올바르지 않습니다.");
        }
        checkPublicDuplicate(name, id);
        channel.update(name, description);
        return mapper.toDto(channel);
    }

    @Transactional
    public void delete(UUID id) { channelRepository.delete(requireChannel(id)); }

    private Channel requireChannel(UUID id) {
        return channelRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("채널을 찾을 수 없습니다."));
    }

    private void checkPublicDuplicate(String name, UUID excludeId) {
        boolean duplicate = channelRepository.findAllByType(ChannelType.PUBLIC).stream()
                .anyMatch(channel -> !channel.getId().equals(excludeId) &&
                        channel.getName().equalsIgnoreCase(name));
        if (duplicate) throw new IllegalArgumentException("이미 존재하는 채널 이름입니다.");
    }
}
