package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "users")
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class User extends BaseUpdatableEntity {

    @Column(nullable = false, length = 50, unique = true)
    private String username;

    @Column(nullable = false, length = 100, unique = true)
    private String email;

    @Column(nullable = false, length = 255)
    private String password;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", unique = true)
    private BinaryContent profile;

    @OneToOne(
            mappedBy = "user",
            fetch = FetchType.LAZY,
            cascade = jakarta.persistence.CascadeType.ALL,
            orphanRemoval = true
    )
    private UserStatus status;

    public User(String username, String email, String password) {
        super();

        validateRequired(username, "사용자 이름");
        validateRequired(email, "이메일");
        validateRequired(password, "비밀번호");

        this.username = username;
        this.email = email;
        this.password = password;
    }

    public User(String name, String email) {
        this(name, email, "temporary-password");
    }

    public String getName() {
        return username;
    }

    public void update(
            String username,
            String email,
            String password,
            BinaryContent profile
    ) {
        validateRequired(username, "사용자 이름");
        validateRequired(email, "이메일");
        validateRequired(password, "비밀번호");

        this.username = username;
        this.email = email;
        this.password = password;
        this.profile = profile;
    }

    public void update(String name, String email) {
        update(name, email, this.password, this.profile);
    }

    public void updateProfile(BinaryContent profile) {
        this.profile = profile;
    }

    public void updateStatus(UserStatus status) {
        this.status = status;
    }

    private void validateRequired(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + "은(는) 필수입니다.");
        }
    }
}