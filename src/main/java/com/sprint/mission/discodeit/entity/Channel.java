package com.sprint.mission.discodeit.entity;


import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;


@Getter
public class Channel extends BaseUpdatableEntity {
    private static final long serialVersionUID = 1L;

    private String name;
    private ChannelType type;
    private String description;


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


