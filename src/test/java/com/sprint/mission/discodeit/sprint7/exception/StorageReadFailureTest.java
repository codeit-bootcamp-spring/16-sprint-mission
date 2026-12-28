package com.sprint.mission.discodeit.sprint7.exception;

import com.sprint.mission.discodeit.controller.BinaryContentController;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.basic.BasicBinaryContentService;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.storage.LocalBinaryContentStorage;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class StorageReadFailureTest {

    @Test
    void returns500WhenMetadataLookupFails() throws Exception {
        UUID fileId = UUID.randomUUID();
        var repository = mock(BinaryContentRepository.class);
        when(repository.findMetadataById(fileId)).thenThrow(new DataAccessResourceFailureException("read failed"));
        var service = new BasicBinaryContentService(repository, mock(LocalBinaryContentStorage.class), new BinaryContentMapperImpl());
        var mvc = standaloneSetup(new BinaryContentController(service, new BinaryContentMapperImpl(), mock(BinaryContentStorage.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        // 과제 명세의 단건 조회 경로로 저장소 읽기 실패를 확인합니다.
        mvc.perform(get("/api/binaryContents/" + fileId))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message")
                        .value("저장소에서 데이터를 처리하지 못했습니다."));
    }
}
