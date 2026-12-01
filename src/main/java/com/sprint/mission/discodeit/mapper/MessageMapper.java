package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Message;

import org.springframework.stereotype.Component;

import java.util.List;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class MessageMapper {

    // 첨부파일 및 작성자의 DTO 변환을 담당하는 Mapper
    private final BinaryContentMapper binaryContentMapper;
    private final UserMapper userMapper;

    // Message 엔티티를 MessageDto로 변환한다.
    public MessageDto toDto(Message message) {

        // 1. 메시지 작성자를 UserDto로 변환한다.
        UserDto author = userMapper.toDto(message.getAuthor());

        // 2. 첨부파일 목록을 BinaryContentDto 목록으로 변환한다.
        List<BinaryContentDto> attachments =
                message.getAttachments()
                        .stream()
                        .map(binaryContentMapper::toDto)
                        .toList();

        // 3. 메시지 정보를 MessageDto로 변환하여 반환한다.
        return new MessageDto(
                message.getId(),
                message.getCreatedAt(),
                message.getUpdatedAt(),
                message.getContent(),
                message.getChannel().getId(),
                author,
                attachments
        );
    }
}
