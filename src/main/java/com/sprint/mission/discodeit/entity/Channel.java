package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;

import java.util.*;

@Getter
public class Channel extends BaseUpdatableEntity {
    private ChannelType type;
    private String name;
    private String description;

    public Channel(String name, String description, ChannelType type) {
        this.name = name;
        this.description = description;
        this.type = type;
    }

    public Channel(ChannelType type) {
        if (type != ChannelType.PRIVATE) throw new IllegalArgumentException("비공개 채널만 이름과 설명을 생략할 수 있습니다.");
        this.type = type;
    }

    public void update(String newName, String newDescription) {
        if (newName != null && !newName.equals(this.name)) {
            this.name = newName;
        }

        if (newDescription != null && !newDescription.equals(this.description)) {
            this.description = newDescription;
        }
    }
}
