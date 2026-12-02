package com.sprint.mission.discodeit.entity;


import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.*;
import lombok.Getter;

@Table(name = "channels")
@Entity
@Getter
public class Channel extends BaseUpdatableEntity {
    private static final long serialVersionUID = 1L;

    @Column(length = 100)
    private String name;

    @Column(nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private ChannelType type;

    @Column(length = 500)
    private String description;


    protected Channel() {
    }
    public Channel(ChannelType type,String name, String description) {

        this.name = name;
        this.type = type;
        this.description = description;


    }




    public void update(String name,String description) {
        if (name != null) {
            this.name = name;
        }
        if (description != null) {
            this.description = description;
        }
        updateTime();
    }


}


