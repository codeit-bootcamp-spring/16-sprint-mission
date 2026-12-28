package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import com.sprint.mission.discodeit.exception.channel.PublicChannelMetadataRequiredException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Table(name = "channels")
@Entity
@NoArgsConstructor
@Getter
public class Channel extends BaseUpdatableEntity {
    @Enumerated(value = EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ChannelType type;

    @Column(length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    public Channel(String name, String description, ChannelType type) {
        this.name = name;
        this.description = description;
        this.type = type;
    }

    public Channel(ChannelType type) {
        if (type != ChannelType.PRIVATE)
            throw PublicChannelMetadataRequiredException.withChannelType(type);
        this.type = type;
    }

    public void update(String newName, String newDescription) {
        if (newName != null && !newName.equals(name)) {
            this.name = newName;
        }

        if (newDescription != null && !newDescription.equals(description)) {
            this.description = newDescription;
        }
    }
}
