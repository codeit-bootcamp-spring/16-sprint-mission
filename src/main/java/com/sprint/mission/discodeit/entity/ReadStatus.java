package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import java.time.Instant;

import lombok.Getter;

@Getter // Lombok을 통해 모든 필드의 Getter 메서드를 자동 생성한다.
public class ReadStatus extends BaseUpdatableEntity {

    // 사용자 객체를 참조하는 필드
    private User user;

    // 채널 객체를 참조하는 필드
    private Channel channel;

    // 마지막으로 읽은 시각을 저장하는 필드
    private Instant lastReadAt;

    // JPA에서 엔티티 객체를 생성하기 위한 기본 생성자
    protected ReadStatus() {
    }

    // 읽기 상태 객체를 생성하고 전달받은 정보를 초기화한다.
    public ReadStatus(User user, Channel channel, Instant lastReadAt) {
        super(); // 부모 클래스의 기본 생성자를 호출한다.

        this.user = user;
        this.channel = channel;
        this.lastReadAt = lastReadAt;
    }

    // 마지막으로 읽은 시각을 갱신합니다.
    public void updateLastReadAt(Instant lastReadAt) {
        this.lastReadAt = lastReadAt;
    }
}