package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.controller.BinaryContentDownloadController;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.basic.BasicBinaryContentService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class BinaryContentStreamingTest {
    private final BinaryContentRepository repository = mock(BinaryContentRepository.class);
    private final BasicBinaryContentService service = new BasicBinaryContentService(repository);

    @Test
    void metadataUsesProjectionAndPreservesRequestedOrder() {
        var file = new BinaryContent("first.png", "image/png", new byte[]{1});
        var second = new BinaryContent("second.txt", "text/plain", new byte[]{2});
        var missing = UUID.randomUUID();
        var firstMetadata = BinaryContentMetadata.from(file);
        var secondMetadata = BinaryContentMetadata.from(second);
        when(repository.findMetadataById(file.getId())).thenReturn(Optional.of(firstMetadata));
        when(repository.findAllMetadataByIds(List.of(file.getId(), missing, second.getId())))
                .thenReturn(List.of(secondMetadata, firstMetadata));

        assertEquals(firstMetadata, service.findMetadataById(file.getId()));
        assertEquals(List.of(firstMetadata, secondMetadata),
                service.findAllMetadataByIdIn(List.of(file.getId(), missing, second.getId(), file.getId())));
        verify(repository, never()).findById(any());
    }

    @Test
    void downloadsOriginalBytesWithSafeContentDispositionAndMissingFileReturns404() throws Exception {
        byte[] bytes = {1, 2, 3};
        var file = new BinaryContent("active.html", "text/html", bytes);
        when(repository.findById(file.getId())).thenReturn(Optional.of(file));
        var mvc = standaloneSetup(new BinaryContentDownloadController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();

        mvc.perform(get("/api/binaryContents/{id}/download", file.getId()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(bytes));
        mvc.perform(get("/api/binaryContents/{id}/download", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
