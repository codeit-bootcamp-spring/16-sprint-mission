package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import lombok.Getter;
import lombok.Setter;

import java.util.*;

@Getter
public class User extends BaseUpdatableEntity {
    private String name;
    private String email;
    private String password;

    @Setter
    private BinaryContent profile;

    @Setter
    private UserStatus status;

    public User(String name, String email, String password) {
        this.name = name;
        this.email = email;
        this.password = password;
    }

    public void update(String newName, String newEmail, String newPassword) {
        if (newName != null && !newName.equals(this.name)) {
            this.name = newName;
        }
        if (newEmail != null && !newEmail.equals(this.email)) {
            this.email = newEmail;
        }
        if (newPassword != null && !newPassword.equals(this.password)) {
            this.password = newPassword;
        }
    }
}
