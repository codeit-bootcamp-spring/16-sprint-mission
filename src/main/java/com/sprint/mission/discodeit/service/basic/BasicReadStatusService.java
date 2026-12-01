package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ReadStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicReadStatusService implements ReadStatusService {
    private final ReadStatusRepository readStatusRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;

    @Override
    @Transactional
    public ReadStatus create(ReadStatusDto.Request request) {
        if (request.getUserId() == null || request.getChannelId() == null) {
            throw new IllegalArgumentException("userId와 channelId는 필수임");
        }
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new NoSuchElementException("해당 id의 유저가 없음"));
        Channel channel = channelRepository.findById(request.getChannelId())
                .orElseThrow(() -> new NoSuchElementException("해당 id의 채널이 없음"));

        if (readStatusRepository.existsByUserIdAndChannelId(user.getId(), channel.getId())) {
            throw new IllegalStateException("ReadStatus가 중복됨");
        }

        ReadStatus readStatus = new ReadStatus();
        readStatus.setUser(user);
        readStatus.setChannel(channel);
        readStatus.update(request.getLastReadAt()); // null이면 기본값(생성 시각) 유지
        return readStatusRepository.save(readStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public ReadStatus find(UUID statusId) {
        return readStatusRepository.findById(statusId)
                .orElseThrow(() -> new NoSuchElementException("해당 id를 가진 read status가 존재하지 않음"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReadStatus> findAllByUserId(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new NoSuchElementException("해당 id의 유저는 존재하지 않음");
        }
        return readStatusRepository.findAllByUserId(userId);
    }

    @Override
    @Transactional
    public ReadStatus update(UUID readStatusId, ReadStatusDto.UpdateReq request) {
        if (request.getNewLastReadAt() == null) {
            throw new IllegalArgumentException("요청에 부적절한 인자가 들어옴");
        }
        ReadStatus readStatus = readStatusRepository.findById(readStatusId)
                .orElseThrow(() -> new NoSuchElementException("해당 id의 read status는 존재하지 않음"));

        if (request.getNewLastReadAt().isAfter(Instant.now())) {
            throw new IllegalArgumentException("최근 읽은 시간이 현재보다 이후일 수 없음");
        }
        readStatus.update(request.getNewLastReadAt());
        return readStatusRepository.save(readStatus);
    }

    @Override
    @Transactional
    public void delete(UUID statusId) {
        if (!readStatusRepository.existsById(statusId)) {
            throw new NoSuchElementException("해당 id의 read status는 존재하지 않음");
        }

        readStatusRepository.deleteById(statusId);
    }
}
