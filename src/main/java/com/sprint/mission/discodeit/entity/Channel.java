package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "channels")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Channel extends BaseUpdatableEntity {

    @Column(length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ChannelType type;

    public Channel(String name, String description) {
        this(name, description, ChannelType.PUBLIC);
    }

    public Channel(String name, String description, ChannelType type) {
        super();

        if (type == null) {
            throw new IllegalArgumentException("채널 유형은 필수입니다.");
        }

        if (type == ChannelType.PUBLIC) {
            validateRequired(name, "채널 이름");
        }

        this.name = name;
        this.description = description;
        this.type = type;
    }

    public void update(String name, String description) {
        if (type == ChannelType.PRIVATE) {
            throw new IllegalStateException("비공개 채널은 수정할 수 없습니다.");
        }

        if (name != null) {
            validateRequired(name, "채널 이름");
            this.name = name;
        }

        if (description != null) {
            this.description = description;
        }
    }

    private void validateRequired(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + "은(는) 필수입니다."
            );
        }
    }
}