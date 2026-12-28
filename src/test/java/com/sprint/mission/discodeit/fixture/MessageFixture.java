package com.sprint.mission.discodeit.fixture;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import org.springframework.test.util.ReflectionTestUtils;

public class MessageFixture {
    public static Message defaultMessage() {
        return builder().build();
    }

    public static MessageCreateRequest defaultCreateRequest(UUID authorId, UUID channelId) {
        return new MessageCreateRequest(authorId, "안녕하세요!", channelId);
    }

    public static MessageUpdateRequest defaultUpdateRequest() {
        return new MessageUpdateRequest("수정된 메세지입니다.");
    }

    public static MessageDto defaultDto() {
        return new MessageDto(UUID.randomUUID(), Instant.now(), Instant.now(), "안녕하세요!",
                UUID.randomUUID(), UserFixture.defaultDto(), List.of());
    }

    @Builder
    private static Message create(
            UUID id, User author, Channel channel, String content, List<BinaryContent> attachments) {
        Message message = new Message(
                author != null ? author : UserFixture.defaultUser(),
                channel != null ? channel : ChannelFixture.defaultChannel(),
                content);
        attachments.forEach(message::addAttachment);
        if (id != null) {
            ReflectionTestUtils.setField(message, "id", id);
        }
        return message;
    }

    public static class MessageBuilder {
        private String content = "안녕하세요!";
        private List<BinaryContent> attachments = List.of();
    }
}
