package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;

@Entity
@Table(
        name = "read_statuses",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_read_statuses_user_channel",
                        columnNames = {"user_id", "channel_id"}
                )
        }
)
@Getter // Lombok을 통해 모든 필드의 Getter 메서드를 자동 생성한다.
public class ReadStatus extends BaseUpdatableEntity {

    // 사용자 객체를 참조하는 단방향 다대일 연관관계
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // 채널 객체를 참조하는 단방향 다대일 연관관계
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "channel_id", nullable = false)
    private Channel channel;

    // 마지막으로 읽은 시각을 저장하는 필드
    @Column(name = "last_read_at", nullable = false)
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
