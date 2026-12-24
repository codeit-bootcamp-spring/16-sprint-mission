package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.exception.channel.ChannelNameRequiredException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import com.sprint.mission.discodeit.entity.type.ChannelType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "channels")
@Getter
public class Channel extends BaseUpdatableEntity {

    // 채널 유형을 문자열 형태로 저장하는 필드
    @Enumerated(EnumType.STRING)
    @Column(name = "type", length = 10, nullable = false)
    private ChannelType type;

    // 채널 이름을 저장하는 필드
    @Column(name = "name", length = 100)
    private String name;

    // 채널 설명을 저장하는 필드
    @Column(name = "description", length = 500)
    private String description;

    // JPA에서 엔티티 객체를 생성하기 위한 기본 생성자
    protected Channel() {
    }

    // PUBLIC 채널 생성
    public Channel(String name, String description) {

        // 채널 이름을 생성할 때 null값 이거나 공백일때 예외 처리하는 검사입니다.
        if (name == null || name.isBlank()) {
            throw new ChannelNameRequiredException();
        }

        this.type = ChannelType.PUBLIC;
        this.name = name;
        this.description = description;
    }

    // PRIVATE 채널 생성
    public static Channel createPrivateChannel() {

        Channel channel = new Channel();

        channel.type = ChannelType.PRIVATE;
        channel.name = null;
        channel.description = null;

        return channel;
    }

    // 전달받은 채널 이름으로 현재 객체의 이름을 변경한다.
    public void changeName(String name) {
        if (type == ChannelType.PRIVATE) {
            throw new PrivateChannelUpdateException(getId());
        }

        // 이름이 null 이거나 공백이면 예외 처리한다.
        if (name == null || name.isBlank()) {
            throw new ChannelNameRequiredException();
        }

        this.name = name;
    }

    // 전달받은 설명으로 현재 객체의 설명을 변경한다.
    public void changeDescription(String description) {
        if (type == ChannelType.PRIVATE) {
            throw new PrivateChannelUpdateException(getId());
        }

        this.description = description;
    }

    @Override
    public String toString() {
        return "Channel{id:'" + getId()
                + "', type:'" + type
                + "', name:'" + name
                + "', description:'" + description
                + ", createdAt:" + getCreatedAt()
                + ", updatedAt:" + getUpdatedAt()
                + "}\n";
    }
}
