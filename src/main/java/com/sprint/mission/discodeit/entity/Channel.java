package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@NoArgsConstructor
@Getter
@Table(name = "channels")
public class Channel extends BaseUpdatableEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ChannelType type;

    @Column(length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    public Channel(
            ChannelType type,
            String name,
            String description
    ) {
        Validation.validateNull(type, "type");

        if (type == ChannelType.PUBLIC) {
            Validation.validateBlank(name, "name");
        } else {
            name = null;
            description = null;
        }

        this.type = type;
        this.name = name;
        this.description = description;
    }

    public void changeName(String name) {
        Validation.validateBlank(name, "name");

        this.name = name;
        super.update();
    }

    public void changeDescription(String description) {
        this.description = description;

        super.update();
    }
}
