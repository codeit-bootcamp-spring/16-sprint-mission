package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.exception.user.UsernameRequiredException;
import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import java.time.Instant;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "users")
@Getter // Lombok을 통해 Getter 메서드를 자동 생성한다.
public class User extends BaseUpdatableEntity {

    // 사용자 이름을 저장하는 필드
    @Column(name = "username", length = 50,
            nullable = false, unique = true)
    private String username;

    // 사용자 이메일을 저장하는 필드
    @Column(name = "email", length = 100,
            nullable = false, unique = true)
    private String email;

    // 암호화된 사용자 비밀번호를 저장하는 필드
    @Column(name = "password", length = 60, nullable = false)
    private String password;

    // 프로필 이미지 객체를 참조하는 단방향 일대일 연관관계
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", unique = true)
    private BinaryContent profile;

    // 사용자 상태 객체를 참조하는 양방향 일대일 연관관계
    @OneToOne(
            mappedBy = "user",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private UserStatus status;

    // JPA에서 엔티티 객체를 생성하기 위한 기본 생성자
    protected User() {
    }

    // 유저 객체를 생성하고 전달받은 정보를 초기화한다.
    public User(String username, String email,
                String password, BinaryContent profile) {

        // 사용자 이름이 null이거나 공백이면 예외를 발생시킨다.
        if (username == null || username.isBlank()) {
            throw new UsernameRequiredException();
        }

        this.username = username;
        this.email = email;
        this.password = password;
        this.profile = profile;

        // 사용자 상태 객체를 생성하고 양방향 참조 관계를 설정한다.
        this.status = new UserStatus(this, Instant.now());
    }

    // 전달받은 유저 이름으로 현재 객체의 이름을 변경한다.
    public void changeName(String username) {

        if (username == null || username.isBlank()) {
            throw new UsernameRequiredException();
        }

        this.username = username;
    }

    // 전달받은 이메일로 현재 객체의 이메일을 변경한다.
    public void changeEmail(String email) {
        this.email = email;
    }

    // 전달받은 암호화된 비밀번호로 현재 객체의 비밀번호를 변경한다.
    public void changePassword(String password) {
        this.password = password;
    }

    // 전달받은 프로필 이미지 객체로 현재 객체의 프로필을 변경한다.
    public void changeProfile(BinaryContent profile) {
        this.profile = profile;
    }

    @Override
    public String toString() {
        return "User{id:'" + getId() + "'},{" + "username:'" + username + "'},{createdAt: "
                + getCreatedAt() + " },{updatedAt: " + getUpdatedAt() + " }\n";
    }
}
