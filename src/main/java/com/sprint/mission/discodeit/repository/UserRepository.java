package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    String SUMMARY_SELECT = """
            select u.id as id, u.username as username, u.email as email,
                   u.createdAt as createdAt, u.updatedAt as updatedAt, s.lastActiveAt as lastActiveAt,
                   p.id as profileId, p.fileName as fileName, p.size as size, p.contentType as contentType
            from User u left join u.status s left join u.profile p
            """;

    @Query(SUMMARY_SELECT)
    List<UserSummary> findAllSummaries();

    @Query(SUMMARY_SELECT + " where u.id in :ids")
    List<UserSummary> findSummariesByIds(@Param("ids") Collection<UUID> ids);

    Optional<User> findByUsername(String username);

    @Modifying
    @Query("""
            update User u set u.password = :encodedPassword
            where u.id = :id and u.password = :previousPassword
            """)
    int upgradeLegacyPassword(@Param("id") UUID id,
                              @Param("previousPassword") String previousPassword,
                              @Param("encodedPassword") String encodedPassword);

    @Query("select u.password from User u where u.id = :id")
    Optional<String> findStoredPasswordById(@Param("id") UUID id);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, UUID userId);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID userId);

    interface UserSummary {
        UUID getId();
        String getUsername();
        String getEmail();
        Instant getCreatedAt();
        Instant getUpdatedAt();
        Instant getLastActiveAt();
        UUID getProfileId();
        String getFileName();
        Long getSize();
        String getContentType();
    }
}
