package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;

import java.util.UUID;

@Getter
public class User extends BaseUpdatableEntity {

    private String username;
    private String email;
    private String password;

    private BinaryContent profile;
    private UserStatus status;

    public User(String username, String email, String password) {
        this(username, email, password, null);
    }

    public User(String username, String email, String password, BinaryContent profile) {
        super();
        this.username = username;
        this.email = email;
        this.password = password;
        this.profile = profile;
    }

    public UUID getProfileId() {
        return profile == null ? null : profile.getId();
    }

    void attachStatus(UserStatus status) {
        this.status = status;
    }

    public void removeStatus(UserStatus status) {
        if (this.status == status) {
            this.status = null;
        }
    }

    public void update(
            String username,
            String email,
            String password,
            BinaryContent profile
    ) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.profile = profile;
        updateUpdatedAt();
    }

}
