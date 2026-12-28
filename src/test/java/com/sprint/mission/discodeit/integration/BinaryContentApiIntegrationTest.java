package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.fixture.BinaryContentFixture;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BinaryContentApiIntegrationTest {

    private static final String BASE_URL = "/api/binaryContents";
    private static final byte[] BYTES = "data".getBytes();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager em;
    @Autowired
    private BinaryContentRepository binaryContentRepository;
    @Autowired
    private BinaryContentStorage storage;

    @Test
    @DisplayName("저장된 파일 정보를 조회한다")
    void findById_success() throws Exception {
        // given
        UUID id = saveMetadata("cat.jpg").getId();
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL + "/{id}", id));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.fileName").value("cat.jpg"))
                .andExpect(jsonPath("$.size").value(BYTES.length));
    }

    @Test
    @DisplayName("존재하지 않는 파일을 조회하면 404를 반환한다")
    void findById_fail_notFound() throws Exception {
        // when
        ResultActions result = mockMvc.perform(get(BASE_URL + "/{id}", UUID.randomUUID()));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BINARY_CONTENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("여러 파일 정보를 조회한다")
    void findAllByIds_success() throws Exception {
        // given
        UUID id1 = saveMetadata("a.jpg").getId();
        UUID id2 = saveMetadata("b.jpg").getId();
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL)
                .param("binaryContentIds", id1.toString(), id2.toString()));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$[*].fileName", containsInAnyOrder("a.jpg", "b.jpg")));
    }

    @Test
    @DisplayName("없는 파일이 하나라도 포함되면 다건 조회에 실패한다")
    void findAllByIds_fail_partiallyMissing() throws Exception {
        // given
        UUID id = saveMetadata("a.jpg").getId();
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL)
                .param("binaryContentIds", id.toString(), UUID.randomUUID().toString()));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BINARY_CONTENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("저장소의 파일을 다운로드한다")
    void download_success() throws Exception {
        // given
        UUID id = saveMetadata("cat.jpg").getId();
        storage.put(id, BYTES);
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL + "/{id}/download", id));

        // then
        result.andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")))
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(BYTES));
    }

    @Test
    @DisplayName("메타데이터는 있지만 실제 파일이 없으면 500을 반환한다")
    void download_fail_fileMissing() throws Exception {
        // given
        UUID id = saveMetadata("cat.jpg").getId();
        flushAndClear();

        // when
        ResultActions result = mockMvc.perform(get(BASE_URL + "/{id}/download", id));

        // then
        result.andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("STORAGE_FILE_NOT_FOUND"));
    }

    private BinaryContent saveMetadata(String fileName) {
        return binaryContentRepository.save(
                BinaryContentFixture.builder()
                        .fileName(fileName).size((long) BYTES.length).contentType(MediaType.IMAGE_JPEG_VALUE).build());
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }
}
