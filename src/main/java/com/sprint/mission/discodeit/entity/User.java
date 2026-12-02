package com.sprint.mission.discodeit.entity;


import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;


@Getter
public class User extends BaseUpdatableEntity {

    private String username;
    private String password;
    private String email;
    private BinaryContent profile;
    private UserStatus status;


    public UserStatus createStatus(Instant lastActiveAt) {
        this.status = new UserStatus(this, lastActiveAt);
        return this.status;
    }

    public User(String username, String password, String email) {

        this.username = username;
        this.password = password;
        this.email = email;

    }

    public void updateProfile(BinaryContent profile) {
        this.profile = profile;
        updateTime();
    }

    public UUID getProfileId() {
        return profile == null ? null : profile.getId();
    }


    public void update(String username, String password, String email) {
        if (username != null) {
            this.username = username;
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

