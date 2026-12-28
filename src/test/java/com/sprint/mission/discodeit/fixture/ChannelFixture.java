package com.sprint.mission.discodeit.fixture;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import org.springframework.test.util.ReflectionTestUtils;

public class ChannelFixture {
    public static Channel defaultChannel() {
        return builder().build();
    }

    public static PublicChannelCreateRequest defaultCreateRequest() {
        return new PublicChannelCreateRequest("위클리 페이퍼", "매주 위클리 페이퍼 토픽을 제공하는 채널입니다.");
    }

    public static PublicChannelUpdateRequest defaultUpdateRequest() {
        return new PublicChannelUpdateRequest("QR 코드", "매일 출결을 위한 QR 코드를 제공하는 채널입니다.");
    }

    public static ChannelDto defaultDto() {
        return new ChannelDto(UUID.randomUUID(), ChannelType.PUBLIC, "위클리 페이퍼",
                "매주 위클리 페이퍼 토픽을 제공하는 채널입니다.", List.of(), null);
    }

    // PRIVATE 채널은 이름과 설명이 없음
    @Builder
    private static Channel create(UUID id, ChannelType type, String name, String description) {
        Channel channel = type == ChannelType.PRIVATE
                ? new Channel(ChannelType.PRIVATE)
                : new Channel(name, description, type);
        if (id != null) {
            ReflectionTestUtils.setField(channel, "id", id);
        }
        return channel;
    }

    public static class ChannelBuilder {
        private ChannelType type = ChannelType.PUBLIC;
        private String name = "위클리 페이퍼";
        private String description = "매주 위클리 페이퍼 토픽을 제공하는 채널입니다.";
    }
}
