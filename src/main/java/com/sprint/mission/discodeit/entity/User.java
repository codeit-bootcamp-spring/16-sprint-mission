package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Table(name="users")
public class User extends BaseUpdatableEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false,unique = true, length = 100)
    private String email;

    @Column(nullable = false, length = 60)
    private String password;

    @OneToOne(fetch= FetchType.LAZY, cascade=CascadeType.ALL,orphanRemoval = true)
    @JoinColumn(name="profile_id")
    private BinaryContent profile;

    @OneToOne(mappedBy = "user",fetch =FetchType.LAZY,cascade=CascadeType.ALL,orphanRemoval = true)// BinaryContent
    private UserStatus status;

    public User(String username, String email, String password, BinaryContent profile) {

        this.username = username;
        this.email = email;
        this.password = password;
        this.profile=profile;
    }
    public void setStatus(UserStatus status){
        this.status=status;
        if(status !=null && status.getUser()!=this){
            status.setUser(this);
        }
    }

    public void update(String newUsername, String newEmail, String newPassword, BinaryContent newProfile) {
        if (newUsername != null && !newUsername.equals(this.username)) {
            this.username = newUsername;
        }
        if (newEmail != null && !newEmail.equals(this.email)) {
            this.email = newEmail;
        }
        if (newPassword != null && !newPassword.equals(this.password)) {
            this.password = newPassword;
        }
        if (newProfile != null && !newProfile.equals(this.profile)) {
            this.profile = newProfile;
        }
    }
    public UUID getProfileId() {
        return Optional.ofNullable(this.profile)
                .map(BinaryContent::getId)
                .orElse(null);
    }

    public Boolean isOnline() {
        return Optional.ofNullable(this.status)
                .map(UserStatus::isOnline)
                .orElse(null);
    }
}
