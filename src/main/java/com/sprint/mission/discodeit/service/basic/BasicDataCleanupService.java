package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.BusinessLogicException;
import com.sprint.mission.discodeit.exception.ExceptionCode;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.DataCleanupService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicDataCleanupService implements DataCleanupService {

    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusRepository readStatusRepository;

    @Override
    @Transactional
    public void deleteUserData(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new BusinessLogicException(ExceptionCode.USER_NOT_FOUND, userId));

        List<ReadStatus> readStatuses =
                readStatusRepository.findByUserId(userId);

        for (ReadStatus readStatus : readStatuses) {
            Channel channel = readStatus.getChannel();

            readStatusRepository.delete(readStatus);

            if (channel.getType() == ChannelType.PRIVATE
                    && readStatusRepository.findByChannelId(channel.getId()).isEmpty()) {
                deleteChannel(channel);
            }
        }

        userRepository.delete(user);
    }

    @Override
    @Transactional
    public void deleteMessageData(UUID messageId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() ->
                        new BusinessLogicException(ExceptionCode.MESSAGE_NOT_FOUND, messageId));

        messageRepository.delete(message);
    }

    @Override
    @Transactional
    public void deleteChannelData(UUID channelId) {
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() ->
                        new BusinessLogicException(ExceptionCode.CHANNEL_NOT_FOUND, channelId));

        deleteChannel(channel);
    }

    private void deleteChannel(Channel channel) {
        List<Message> messages =
                messageRepository.findByChannelId(channel.getId());

        messageRepository.deleteAll(messages);

        readStatusRepository.deleteByChannelId(channel.getId());

        channelRepository.delete(channel);
    }
}