package com.sprint.mission.discodeit.entity;


import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;

import java.util.UUID;


@Getter
public class User extends BaseUpdatableEntity {

    private static final long serialVersionUID = 1L;

    private String name;
    private String password;
    private String email;
    private UUID profileId;



    public User(String name, String password, String email) {

        this.name = name;
        this.password = password;
        this.email = email;

    }

    public void updateProfile(UUID profileId) {
        this.profileId = profileId;
        updateTime();
    }


    public void update(String name, String password, String email) {
        if (name != null) {
            this.name = name;
        }
        if (password != null) {
            this.password = password;
        }
        if (email != null) {
            this.email = email;
        }
        updateTime();
    }
}

