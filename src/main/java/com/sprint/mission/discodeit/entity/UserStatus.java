package com.sprint.mission.discodeit.entity;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Duration;
import java.time.Instant;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Table(name = "user_statuses")
public class UserStatus extends BaseUpdatableEntity {
    private static final Duration ONLINE_THRESHOLD = Duration.ofMinutes(5);

    @OneToOne(fetch = FetchType.LAZY) // 응답에는 id만 사용
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private Instant lastActiveAt = Instant.now();

    // 연관 관계 편의 메서드
    public void addUser(User user) {
        this.user = user;
        if (user.getUserStatus() != this) {
            user.setUserStatus(this);
        }
    }

    public void update(Instant lastActiveAt) {
        if (lastActiveAt != null && !lastActiveAt.equals(this.lastActiveAt)) {
            this.lastActiveAt = lastActiveAt;
        }
    }

    // 마지막 활동 후 지난 시간 계산
    private Duration getInactiveDuration() {
        return Duration.between(lastActiveAt, Instant.now());
    }

    // 활동 중이면 true, 아니면 false 리턴
    public boolean isOnline() {
        return getInactiveDuration().compareTo(ONLINE_THRESHOLD) < 0;
    }
}
