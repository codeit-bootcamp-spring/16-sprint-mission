package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.message.MessageDto;
import com.sprint.mission.discodeit.entity.Message;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

@Mapper(
        componentModel = "spring",
        uses = { BinaryContentMapper.class, UserMapper.class },
        // nullValueIterableMappingStrategy는 리스트 같은 Iterable 타입을 매핑할 때,
        // 전달받은 값이 null이면, 어떻게 처리할지 지정하는 속성입니다.
        // 이 설정으로 인해, List<BinaryContent> attachments가 null이면, 빈 리스트를 돌려주도록 설정합니다.
        nullValueIterableMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT // RETURN_DEFAULT 는 빈 리스트를 반환
)
public interface MessageMapper {

    @Mapping(source = "channel.id", target = "channelId")
    MessageDto toDto(Message message);
}
/*
import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.dto.message.MessageDto;
import com.sprint.mission.discodeit.dto.message.MessageResponse;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.entity.Message;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class MessageMapper {
    private final BinaryContentMapper binaryContentMapper;
    private final UserMapper userMapper;

    public MessageDto toDto(Message message) {
        UUID channelId = null;
        UserDto author = null;
        List<BinaryContentDto> attachments = new ArrayList<>();

        if (message.getChannel() != null) {
            channelId = message.getChannel().getId();
        }
        if (message.getAuthor() != null) {
            author = this.userMapper.toDto(message.getAuthor());
        }
        if (message.getAttachments() != null && !message.getAttachments().isEmpty()) {
            attachments = message.getAttachments().stream()
                    .map(this.binaryContentMapper::toDto)
                    .toList();
        }

        return new MessageDto(
                message.getId(),
                message.getCreatedAt(),
                message.getUpdatedAt(),
                message.getContent(),
                channelId,
                author,
                attachments
        );
    }
}
 */
