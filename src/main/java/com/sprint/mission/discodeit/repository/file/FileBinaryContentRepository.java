package com.sprint.mission.discodeit.repository.file;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;

@Slf4j
@Repository
@ConditionalOnProperty(prefix = "discodeit.repository", name = "type", havingValue = "file")
public class FileBinaryContentRepository implements BinaryContentRepository {

    private final Path directory;

    @Autowired
    public FileBinaryContentRepository(
            @Value("${discodeit.repository.file-directory}") String baseDirectory
    ) {
        this(Paths.get(baseDirectory).resolve("binary-contents"));
    }

    public FileBinaryContentRepository(Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.directory);
        } catch (IOException exception) {
            throw new IllegalStateException("바이너리 콘텐츠 저장 디렉터리를 만들 수 없습니다.", exception);
        }
    }

    @PostConstruct
    public synchronized void migrateLegacyFiles() {
        // Process one legacy file at a time before serving application requests.
        try (var files = Files.list(directory)) {
            var iterator = files.filter(path -> path.getFileName().toString().endsWith(".ser")).iterator();
            while (iterator.hasNext()) {
                Path path = iterator.next();
                UUID id = UUID.fromString(path.getFileName().toString().replace(".ser", ""));
                findStoredFile(id);
                archiveLegacyFile(id);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("기존 첨부 파일을 변환하지 못했습니다.", exception);
        }
    }

    @Override
    public synchronized void save(BinaryContent content) {
        Path metadataFile = metadataFile(content.getId());
        // Stored content is immutable; repeated saves of the same ID are idempotent.
        if (Files.exists(metadataFile)) {
            return;
        }
        Path bytesFile = directory.resolve(content.getId() + "-" + UUID.randomUUID() + ".bin");
        Path temporaryMetadata = null;
        boolean committed = false;
        try {
            Files.write(bytesFile, content.getData());
            temporaryMetadata = Files.createTempFile(directory, "metadata-", ".tmp");
            StoredFile stored = new StoredFile(BinaryContentMetadata.from(content),
                    bytesFile.getFileName().toString());
            try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(temporaryMetadata))) {
                output.writeObject(stored);
            }
            try {
                Files.move(temporaryMetadata, metadataFile, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryMetadata, metadataFile);
            }
            committed = true;
        } catch (IOException exception) {
            throw new IllegalStateException("바이너리 콘텐츠를 저장할 수 없습니다.", exception);
        } finally {
            if (!committed) {
                removeIncompleteFile(bytesFile);
                if (temporaryMetadata != null) {
                    removeIncompleteFile(temporaryMetadata);
                }
            }
        }
    }

    private void removeIncompleteFile(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            log.warn("불완전한 파일을 정리하지 못했습니다: {}", path, exception);
        }
    }

    @Override
    public synchronized Optional<BinaryContent> findById(UUID id) {
        return findStoredFile(id).map(stored -> {
            try {
                return BinaryContent.restore(stored.metadata(), Files.readAllBytes(bytesPath(stored)));
            } catch (IOException exception) {
                throw new IllegalStateException("바이너리 콘텐츠를 읽을 수 없습니다.", exception);
            }
        });
    }

    @Override
    public synchronized Optional<BinaryContentMetadata> findMetadataById(UUID id) {
        return findStoredFile(id).map(StoredFile::metadata);
    }

    @Override
    public synchronized Optional<Path> findFilePathById(UUID id) {
        return findStoredFile(id).map(this::bytesPath);
    }

    @Override
    public synchronized List<BinaryContent> findAll() {
        TreeSet<UUID> ids = new TreeSet<>();
        try (var files = Files.list(directory)) {
            files.map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".meta") || name.endsWith(".ser"))
                    .forEach(name -> ids.add(UUID.fromString(name.substring(0, name.lastIndexOf('.')))));
        } catch (IOException exception) {
            throw new IllegalStateException("바이너리 콘텐츠 파일 목록을 읽을 수 없습니다.", exception);
        }
        List<BinaryContent> contents = new ArrayList<>();
        ids.forEach(id -> findById(id).ifPresent(contents::add));
        return List.copyOf(contents);
    }

    @Override
    public synchronized boolean existsById(UUID id) {
        return Files.exists(metadataFile(id)) || Files.exists(legacyFile(id));
    }

    @Override
    public synchronized boolean deleteById(UUID id) {
        try {
            if (!Files.exists(metadataFile(id))) {
                boolean exists = Files.exists(legacyFile(id));
                if (exists) {
                    archiveLegacyFile(id);
                }
                return exists;
            }
            StoredFile stored = readMetadata(metadataFile(id));
            archiveLegacyFile(id);
            // Keep the stored filename until raw deletion succeeds so failed cleanup can be retried.
            Files.deleteIfExists(bytesPath(stored));
            Files.delete(metadataFile(id));
            return true;
        } catch (IOException exception) {
            throw new IllegalStateException("바이너리 콘텐츠를 삭제할 수 없습니다.", exception);
        }
    }

    private Optional<StoredFile> findStoredFile(UUID id) {
        Path metadataFile = metadataFile(id);
        if (Files.exists(metadataFile)) {
            return Optional.of(readMetadata(metadataFile));
        }
        Path legacyFile = legacyFile(id);
        if (!Files.exists(legacyFile)) {
            return Optional.empty();
        }
        // A legacy serialized object needs one full read during migration.
        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(legacyFile))) {
            BinaryContent content = (BinaryContent) input.readObject();
            if (!id.equals(content.getId())) {
                throw new IllegalStateException("저장된 파일의 ID가 일치하지 않습니다.");
            }
            save(content);
        } catch (IOException | ClassNotFoundException exception) {
            throw new IllegalStateException("기존 바이너리 콘텐츠를 읽을 수 없습니다.", exception);
        }
        archiveLegacyFile(id);
        return Optional.of(readMetadata(metadataFile));
    }

    private void archiveLegacyFile(UUID id) {
        Path legacy = legacyFile(id);
        if (!Files.exists(legacy)) {
            return;
        }
        try {
            Path backup = directory.resolve("legacy-backup");
            Files.createDirectories(backup);
            // Do not replace an earlier backup when retrying.
            Path destination = backup.resolve(legacy.getFileName());
            if (Files.exists(destination)) {
                destination = backup.resolve(id + "-" + UUID.randomUUID() + ".ser");
            }
            Files.move(legacy, destination);
        } catch (IOException exception) {
            throw new IllegalStateException("기존 첨부 파일 원본을 보관하지 못했습니다.", exception);
        }
    }

    private StoredFile readMetadata(Path path) {
        try (ObjectInputStream input = new ObjectInputStream(Files.newInputStream(path))) {
            return (StoredFile) input.readObject();
        } catch (IOException | ClassNotFoundException exception) {
            throw new IllegalStateException("파일 메타데이터를 읽을 수 없습니다.", exception);
        }
    }

    private Path bytesPath(StoredFile stored) {
        Path path = directory.resolve(stored.storedFilename()).normalize();
        if (!path.getParent().equals(directory)) {
            throw new IllegalStateException("잘못된 파일 저장 경로입니다.");
        }
        return path;
    }

    private Path metadataFile(UUID id) {
        return directory.resolve(id + ".meta");
    }

    private Path legacyFile(UUID id) {
        return directory.resolve(id + ".ser");
    }

    private record StoredFile(BinaryContentMetadata metadata, String storedFilename) implements Serializable {
        private static final long serialVersionUID = 1L;
    }
}
