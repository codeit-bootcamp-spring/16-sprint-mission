package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.Getter;

@Getter
@Entity
@Table(name = "channels")
public class Channel extends BaseUpdatableEntity {

    @Getter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ChannelType type;
    @Column(length = 100)
    private String name;
    @Column(length = 500)
    private String description;

    protected Channel() {
    }

    /** 기존 코드와의 호환을 위해 타입을 생략하면 공개 채널로 만듭니다. */
    public Channel(String name, String description) {
        this(ChannelType.PUBLIC, name, description);
    }

    public Channel(ChannelType type, String name, String description) {
        super();
        if (type == null) {
            throw new InvalidInputException("Channel type cannot be null.");
        }
        this.type = type;
        this.name = name;
        this.description = description;
    }

    public void update(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public ChannelType getType() {
        return type == null ? ChannelType.PUBLIC : type;
    }
}
