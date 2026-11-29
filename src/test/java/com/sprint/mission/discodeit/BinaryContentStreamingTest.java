package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.controller.BinaryContentDownloadController;
import com.sprint.mission.discodeit.controller.BinaryContentController;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.repository.file.FileBinaryContentRepository;
import com.sprint.mission.discodeit.repository.jcf.JCFBinaryContentRepository;
import com.sprint.mission.discodeit.service.basic.BasicBinaryContentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.FileSystemResource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class BinaryContentStreamingTest {

    @TempDir
    Path directory;

    @Test
    void streamsRawFileAndMetadataWithoutLoadingEntity() throws Exception {
        var repository = spy(new FileBinaryContentRepository(directory));
        BinaryContent content = new BinaryContent("테스트.png", "image/png", new byte[]{1, 2, 3, 4});
        repository.save(content);
        clearInvocations(repository);
        doThrow(new AssertionError("Streaming must not load the byte-array entity"))
                .when(repository).findById(any());

        var service = new BasicBinaryContentService(repository);
        assertInstanceOf(FileSystemResource.class, service.download(content.getId()).resource());
        MockMvc mvc = standaloneSetup(new BinaryContentDownloadController(service), new BinaryContentController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        String base = "/api/binaryContents/" + content.getId();

        mvc.perform(get(base))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileName").value("테스트.png"))
                .andExpect(jsonPath("$.bytes").doesNotExist())
                .andExpect(jsonPath("$.downloadUrl").value(base + "/download"));
        mvc.perform(get("/api/binaryContents")
                        .param("binaryContentIds", content.getId().toString(),
                                content.getId().toString(), UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].bytes").doesNotExist())
                .andExpect(jsonPath("$[0].downloadUrl").value(base + "/download"));
        mvc.perform(get(base + "/metadata"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(content.getId().toString()))
                .andExpect(jsonPath("$.fileName").value("테스트.png"))
                .andExpect(jsonPath("$.bytes").doesNotExist())
                .andExpect(jsonPath("$.downloadUrl").value(base + "/download"));
        mvc.perform(get("/api/binaryContents/metadata")
                        .param("binaryContentIds", content.getId().toString(), UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].bytes").doesNotExist());
        mvc.perform(get(base + "/download"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(header().string("Content-Length", "4"))
                .andExpect(content().bytes(new byte[]{1, 2, 3, 4}));
        mvc.perform(get(base + "/download").header("Range", "bytes=1-2"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("Content-Range", "bytes 1-2/4"))
                .andExpect(content().bytes(new byte[]{2, 3}));
        verify(repository, never()).findById(any());
    }

    @Test
    void migratesLegacyDataPreservesOriginalAndSurvivesRestartAndDelete() throws Exception {
        BinaryContent content = new BinaryContent("legacy.jpg", "image/jpeg", new byte[]{4, 5, 6});
        Path legacyFile = directory.resolve(content.getId() + ".ser");
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(legacyFile))) {
            output.writeObject(content);
        }
        byte[] serializedOriginal = Files.readAllBytes(legacyFile);

        var repository = new FileBinaryContentRepository(directory);
        repository.migrateLegacyFiles();
        repository.migrateLegacyFiles();
        Path backup = directory.resolve("legacy-backup").resolve(legacyFile.getFileName());
        assertArrayEquals(serializedOriginal, Files.readAllBytes(backup));
        assertFalse(Files.exists(legacyFile));

        var restarted = new FileBinaryContentRepository(directory);
        var metadata = restarted.findMetadataById(content.getId()).orElseThrow();
        assertEquals(content.getId(), metadata.id());
        assertEquals(content.getCreatedAt(), metadata.createdAt());
        assertArrayEquals(content.getData(), Files.readAllBytes(
                restarted.findFilePathById(content.getId()).orElseThrow()));
        assertEquals(1, restarted.findAll().size());
        assertArrayEquals(content.getData(), restarted.findById(content.getId()).orElseThrow().getData());

        new BasicBinaryContentService(restarted).delete(content.getId());
        restarted.migrateLegacyFiles();
        assertFalse(restarted.existsById(content.getId()));
        assertTrue(restarted.findById(content.getId()).isEmpty());
        assertTrue(Files.exists(backup));
    }

    @Test
    void corruptLegacyInputIsPreservedWhenConversionFails() throws Exception {
        UUID id = UUID.randomUUID();
        Path legacy = directory.resolve(id + ".ser");
        Files.writeString(legacy, "not a serialized object");
        var repository = new FileBinaryContentRepository(directory);

        assertThrows(IllegalStateException.class, repository::migrateLegacyFiles);
        assertEquals("not a serialized object", Files.readString(legacy));
        assertFalse(Files.exists(directory.resolve(id + ".meta")));
    }

    @Test
    void listReadsOnlyRequestedFilesAndOmitsMissingIds() {
        var repository = spy(new FileBinaryContentRepository(directory));
        BinaryContent content = new BinaryContent("one.txt", "text/plain", new byte[]{9});
        repository.save(content);
        doThrow(new AssertionError("A list query must not load all stored files"))
                .when(repository).findAll();
        var result = new BasicBinaryContentService(repository)
                .findAllByIdIn(List.of(content.getId(), content.getId(), UUID.randomUUID()));
        assertEquals(1, result.size());
        assertEquals(content.getId(), result.get(0).getId());
        verify(repository, never()).findAll();
    }

    @Test
    void missingFileReturns404AndUntrustedHtmlDownloadsAsAttachment() throws Exception {
        var repository = new FileBinaryContentRepository(directory);
        var controller = new BinaryContentDownloadController(new BasicBinaryContentService(repository));
        MockMvc mvc = standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(get("/api/binaryContents/" + UUID.randomUUID() + "/download"))
                .andExpect(status().isNotFound());
        BinaryContent html = new BinaryContent("example.html", "text/html", new byte[]{1});
        repository.save(html);
        mvc.perform(get("/api/binaryContents/" + html.getId() + "/download"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.startsWith("attachment;")));
    }

    @Test
    void inMemoryRepositoryKeepsSupportedDownloadBehavior() throws Exception {
        var repository = new JCFBinaryContentRepository();
        BinaryContent content = new BinaryContent("jcf.txt", "text/plain", new byte[]{7, 8});
        repository.save(content);
        var download = new BasicBinaryContentService(repository).download(content.getId());
        assertEquals(content.getId(), download.metadata().id());
        try (var stream = download.resource().getInputStream()) {
            assertArrayEquals(content.getData(), stream.readAllBytes());
        }
    }
}
