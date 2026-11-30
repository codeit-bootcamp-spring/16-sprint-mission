package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@NoArgsConstructor
@Getter
@Table(name = "users")
public class User extends BaseUpdatableEntity {

    @Column(nullable = false, length = 50, unique = true)
    private String username;

    @Column(nullable = false, length = 100)
    private String email;

    @Column(nullable = false, length = 60)
    private String password;

    @OneToOne
    @JoinColumn(name = "profile_id", unique = true)
    private BinaryContent profile;

    @OneToOne(
            mappedBy = "user",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private UserStatus status;

    public User(String username, String password, String email) {
        Validation.validateWhitespace(username, "username");
        Validation.validateWhitespace(password, "password");
        if (email != null) {
            Validation.validateWhitespace(email, "email");
            Validation.validateEmailRegex(email);
        }

        this.username = username;
        this.password = password;
        this.email = email;
        this.status = new UserStatus(this);
    }

    public void changeUsername(String username) {
        Validation.validateWhitespace(username, "username");

        this.username = username;
        super.update();
    }

    public void changePassword(String password) {
        Validation.validateWhitespace(password, "password");

        this.password = password;
        super.update();
    }

    public void changeEmail(String email) {
        Validation.validateWhitespace(email, "email");
        Validation.validateEmailRegex(email);

        this.email = email;
        super.update();
    }

    public void changeProfile(BinaryContent profile) {
        Validation.validateNull(profile, "profile");

        this.profile = profile;
        super.update();
    }

    public void deleteEmail() {
        if (this.email != null) {
            this.email = null;
            super.update();
        }
    }

    public void deleteProfile() {
        if (this.profile != null) {
            this.profile = null;
            super.update();
        }
    }
}