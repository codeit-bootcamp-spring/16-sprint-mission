package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BinaryContentDeletionRecoveryTest {
    @Autowired BinaryContentRepository files;
    @Autowired UserRepository users;

    @Test
    void cleanupKeepsReferencedFilesAndCanBeRepeatedAfterDetaching() {
        var file = files.save(new BinaryContent("shared.png", "image/png", 1));
        String name = "file-" + UUID.randomUUID();
        var user = users.save(new User(name, name + "@example.com", "password", file));

        files.deleteUnreferencedByIds(List.of(file.getId()));
        assertTrue(files.existsById(file.getId()));

        user.update(user.getUsername(), user.getEmail(), user.getPassword(), null);
        files.deleteUnreferencedByIds(List.of(file.getId()));
        files.deleteUnreferencedByIds(List.of(file.getId()));
        assertFalse(files.existsById(file.getId()));
    }
}
