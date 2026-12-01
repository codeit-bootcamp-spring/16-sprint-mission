package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.service.basic.UserDtoReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class MessageMapper {

    private final BinaryContentMapper binaryContentMapper;
    private final UserDtoReader userDtoReader;

    public MessageDto toDto(Message message) {
        UUID authorId = message.getAuthorId();
        UserDto author = authorId == null ? null : userDtoReader.findById(authorId);
        List<BinaryContentDto> attachments = message.getAttachments().stream()
                .map(binaryContentMapper::toDto)
                .toList();
        return toDto(message, author, attachments);
    }

    public MessageDto toDto(Message message, UserDto author, List<BinaryContentDto> attachments) {
        return new MessageDto(message.getId(), message.getCreatedAt(), message.getUpdatedAt(),
                message.getContent(), message.getChannelId(), author, attachments);
    }
}
