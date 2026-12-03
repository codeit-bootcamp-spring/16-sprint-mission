package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class MessageMapper {
    private final UserMapper userMapper;
    private final BinaryContentMapper binaryContentMapper;
    public MessageDto toDto(Message message) {
        User author = message.getAuthor();
        UserDto authorDto = author == null ? null : userMapper.toDto(author);
        List<BinaryContentDto> attachments = message.getAttachments().stream().map(binaryContentMapper::toDto).toList();
        return new MessageDto(message.getId(), message.getCreatedAt(), message.getUpdatedAt(),
                            message.getContent(), message.getChannelId(), authorDto, attachments);
    }
}