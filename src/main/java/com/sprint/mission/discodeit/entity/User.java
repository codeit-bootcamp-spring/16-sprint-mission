package com.sprint.mission.discodeit.entity;


import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Table(name = "users")
@Entity
@Getter
public class User extends BaseUpdatableEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 60)
    private String password;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "profile_id", unique = true)
    private BinaryContent profile;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private UserStatus status;


    public UserStatus createStatus(Instant lastActiveAt) {
        this.status = new UserStatus(this, lastActiveAt);
        return this.status;
    }
    public void removeStatus() {
        this.status = null;
    }

    protected User() {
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

