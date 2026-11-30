package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import java.time.Instant;

import lombok.Getter;

@Getter // Lombok을 통해 Getter 메서드를 자동 생성한다.
public class User extends BaseUpdatableEntity {

    // 유저의 필드 선언
    private String username;
    private String email;
    private String password;

    // 프로필 이미지 객체를 참조하는 필드
    private BinaryContent profile;

    // 사용자 상태 객체를 참조하는 필드
    private UserStatus status;

    // JPA에서 엔티티 객체를 생성하기 위한 기본 생성자
    protected User() {
    }

    // 유저 객체를 생성하고 전달받은 정보를 초기화한다.
    public User(String username, String email,
                String password, BinaryContent profile) {

        // 사용자 이름이 null이거나 공백이면 예외를 발생시킨다.
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("사용자 이름은 필수입니다.");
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
            throw new IllegalArgumentException("사용자 이름은 필수입니다.");
        }

        this.username = username;
    }

    @Override
    public String toString() {
        return "User{id:'" + getId() + "'},{" + "username:'" + username + "'},{createdAt: "
                + getCreatedAt() + " },{updatedAt: " + getUpdatedAt() + " }\n";
    }
}