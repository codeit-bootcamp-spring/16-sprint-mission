package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.channel.FindAllChannelsRequest;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.mapper.PageableMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ChannelService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class BasicChannelService implements ChannelService {
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final ReadStatusRepository readStatusRepository;
    private final MessageRepository messageRepository;
    private final ChannelMapper channelMapper;
    private final PageableMapper pageableMapper;

    @Override
    public ChannelDto createPublic(PublicChannelCreateRequest createRequest) {
        String name = createRequest.name();
        String description = createRequest.description();

        log.debug("[Channel] 공개 채널 생성 시작 - name={}", name);

        Channel channel = new Channel(name, description, ChannelType.PUBLIC);
        Channel savedChannel = channelRepository.save(channel);

        log.info("[Channel] 공개 채널 생성 완료 - channelId={}, name={}", savedChannel.getId(), name);

        return channelMapper.toDto(savedChannel, List.of(), List.of());
    }

    @Override
    public ChannelDto createPrivate(PrivateChannelCreateRequest createRequest) {
        List<UUID> userIds = createRequest.participantIds();
        Channel channel = new Channel(ChannelType.PRIVATE);
        List<UUID> distinctUserIds = new ArrayList<>(new LinkedHashSet<>(userIds));

        log.debug("[Channel] 비공개 채널 생성 시작 - participantIds={}", distinctUserIds);

        List<User> users = userRepository.findAllByIdIn(distinctUserIds);
        if (users.size() != distinctUserIds.size()) {
            throw UserNotFoundException.withIds(distinctUserIds);
        }

        Channel savedChannel = channelRepository.save(channel);

        List<ReadStatus> readStatuses = users.stream().map(user -> new ReadStatus(user, savedChannel)).toList();
        readStatusRepository.saveAll(readStatuses);

        log.info("[Channel] 비공개 채널 생성 완료 - channelId={}, participantCount={}",
                savedChannel.getId(), users.size());

        return channelMapper.toDto(savedChannel, readStatuses, List.of());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ChannelDto> findAllByUserId(FindAllChannelsRequest findRequest, Pageable pageable) {
        UUID userId = findRequest.userId();
        Instant cursor = findRequest.cursor() != null ? findRequest.cursor() : Instant.now();

        log.debug("[Channel] 사용자 채널 목록 조회 시작 - userId={}, cursor={}, pageSize={}",
                userId, cursor, pageable.getPageSize());

        Slice<Channel> slice = channelRepository.findAllByUserIdWithCursor(userId, cursor, pageable);

        log.debug("[Channel] 사용자 채널 목록 조회 완료 - userId={}, fetchedCount={}, hasNext={}",
                userId, slice.getNumberOfElements(), slice.hasNext());

        if (slice.isEmpty()) {
            return pageableMapper.toPageResponse(
                    slice,
                    BaseEntity::getCreatedAt,
                    channel -> channelMapper.toDto(channel, List.of(), List.of()));
        }

        List<ReadStatus> readStatuses = readStatusRepository.findAllByChannelIn(slice.getContent());
        List<Message> lastMessages = messageRepository.findLatestMessagesByChannels(slice.getContent());

        log.debug("[Channel] 사용자 채널 목록과 연관된 메세지 읽음 상태 및 최근 메세지 조회 완료 - userId={}, readStatusesCount={}, lastMessagesCount={}",
                userId, readStatuses.size(), lastMessages.size());

        return pageableMapper.toPageResponse(
                slice,
                BaseEntity::getCreatedAt,
                channel -> channelMapper.toDto(channel, readStatuses, lastMessages));
    }

    @Override
    public ChannelDto update(UUID id, PublicChannelUpdateRequest updateRequest) {
        log.debug("[Channel] 채널 수정 시작 - channelId={}", id);

        Channel channel = channelRepository.findById(id)
                .orElseThrow(() -> ChannelNotFoundException.withId(id));

        if (channel.getType() == ChannelType.PRIVATE) {
            throw PrivateChannelUpdateException.withId(id);
        }

        String newName = updateRequest.newName();
        String newDescription = updateRequest.newDescription();

        channel.update(newName, newDescription);

        List<ReadStatus> readStatuses = readStatusRepository.findAllByChannelIn(List.of(channel));
        List<Message> lastMessages = messageRepository.findLatestMessagesByChannels(List.of(channel));

        log.info("[Channel] 공개 채널 수정 완료 - channelId={}, newName={}", id, newName);
        return channelMapper.toDto(channel, readStatuses, lastMessages);
    }

    @Override
    public void delete(UUID id) {
        log.debug("[Channel] 채널 삭제 시작 - channelId={}", id);

        Channel channel = channelRepository.findById(id)
                .orElseThrow(() -> ChannelNotFoundException.withId(id));

        List<Message> messages = messageRepository.findAllByChannelId(id);
        List<ReadStatus> readStatuses = readStatusRepository.findAllByChannelId(id);

        messageRepository.deleteAll(messages);
        readStatusRepository.deleteAll(readStatuses);
        channelRepository.delete(channel);

        log.debug("[Channel] 채널 연관 데이터 삭제 완료 - channelId={}, deletedMessages={}, deletedReadStatuses={}",
                id, messages.size(), readStatuses.size());
        log.info("[Channel] 채널 삭제 완료 - channelId={}, type={}", id, channel.getType());
    }
}
