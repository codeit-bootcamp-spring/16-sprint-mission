package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BinaryContentController.class)
public class BinaryContentControllerTest {
    private static final String BASE_URL = "/api/binaryContents";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BinaryContentService binaryContentService;

    @MockitoBean
    private BinaryContentStorage storage;

    @Test
    @DisplayName("ID로 파일 정보를 조회한다")
    void findById_Success() throws Exception {
        // given
        UUID id = UUID.randomUUID();
        given(binaryContentService.findById(id)).willReturn(createDto(id));

        // when & then
        mockMvc.perform(get(BASE_URL + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.fileName").value("cat.jpg"));
    }

    @Test
    @DisplayName("존재하지 않는 파일을 조회하면 404를 반환한다")
    void findById_NotFound() throws Exception {
        // given
        UUID id = UUID.randomUUID();
        given(binaryContentService.findById(id))
                .willThrow(BinaryContentNotFoundException.withId(id));

        // when & then
        mockMvc.perform(get(BASE_URL + "/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BINARY_CONTENT_NOT_FOUND"))
                .andExpect(jsonPath("$.details.binaryContentId").value(id.toString()));
    }

    @Test
    @DisplayName("여러 파일 정보를 조회한다")
    void findAllByIds_Success() throws Exception {
        // given
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        given(binaryContentService.findAllByIdIn(List.of(id1, id2)))
                .willReturn(List.of(createDto(id1), createDto(id2)));

        // when & then
        mockMvc.perform(get(BASE_URL)
                        .param("binaryContentIds", id1.toString(), id2.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("없는 파일이 포함되면 다건 조회는 404를 반환한다")
    void findAllByIds_NotFound() throws Exception {
        // given
        UUID id = UUID.randomUUID();
        given(binaryContentService.findAllByIdIn(List.of(id)))
                .willThrow(BinaryContentNotFoundException.withIds(List.of(id)));

        // when & then
        mockMvc.perform(get(BASE_URL).param("binaryContentIds", id.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BINARY_CONTENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("파일을 다운로드한다")
    void download_Success() throws Exception {
        // given
        UUID id = UUID.randomUUID();
        BinaryContentDto dto = createDto(id);
        ResponseEntity<?> response = ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"cat.jpg\"")
                .body(new ByteArrayResource("data".getBytes()));

        given(binaryContentService.findById(id)).willReturn(dto);
        willReturn(response).given(storage).download(dto);

        // when & then
        mockMvc.perform(get(BASE_URL + "/{id}/download", id))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("cat.jpg")))
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes("data".getBytes()));
    }

    @Test
    @DisplayName("존재하지 않는 파일은 다운로드할 수 없다")
    void download_NotFound() throws Exception {
        // given
        UUID id = UUID.randomUUID();
        given(binaryContentService.findById(id))
                .willThrow(BinaryContentNotFoundException.withId(id));

        // when & then
        mockMvc.perform(get(BASE_URL + "/{id}/download", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BINARY_CONTENT_NOT_FOUND"));

        // then
        then(storage).should(org.mockito.Mockito.never()).download(any());
    }

    private BinaryContentDto createDto(UUID id) {
        return new BinaryContentDto(id, "cat.jpg", 4L, "image/jpeg");
    }
}