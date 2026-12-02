package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.DynamicUpdate;

import java.util.UUID;

@Getter
@Entity
@DynamicUpdate
@Table(name = "users")
public class User extends BaseUpdatableEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String username;
    @Column(nullable = false, unique = true, length = 100)
    private String email;
    @Column(nullable = false, length = 255)
    private String password;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", unique = true)
    private BinaryContent profile;

    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private UserStatus status;

    protected User() {
    }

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
