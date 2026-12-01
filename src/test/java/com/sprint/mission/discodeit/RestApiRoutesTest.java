package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.controller.BinaryContentController;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import com.sprint.mission.discodeit.controller.BinaryContentDownloadController;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.controller.UserController;
import com.sprint.mission.discodeit.controller.MultipartJsonReader;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class RestApiRoutesTest {

    private final UserService users = mock(UserService.class);
    private final BinaryContentService files = mock(BinaryContentService.class);
    private final MockMvc mvc = standaloneSetup(
            new UserController(users, mock(UserStatusService.class), mock(MultipartJsonReader.class)),
            new BinaryContentController(files, new BinaryContentMapperImpl(), mock(BinaryContentStorage.class)),
            new BinaryContentDownloadController(files))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void userListUsesRestPath() throws Exception {
        when(users.findAll()).thenReturn(List.of());
        mvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
        verify(users).findAll();
    }

    @Test
    void fileJsonEndpointsReturnMetadataWithoutBase64() throws Exception {
        BinaryContent file = new BinaryContent("one.png", "image/png", 2);
        when(files.findMetadataById(file.getId())).thenReturn(BinaryContentMetadata.from(file));
        when(files.findAllMetadataByIdIn(List.of(file.getId()))).thenReturn(List.of(BinaryContentMetadata.from(file)));

        mvc.perform(get("/api/binaryContents/" + file.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileName").value("one.png"))
                .andExpect(jsonPath("$.bytes").doesNotExist())
                .andExpect(jsonPath("$.downloadUrl").value("/api/binaryContents/" + file.getId() + "/download"))
                .andExpect(jsonPath("$.data").doesNotExist());
        mvc.perform(get("/api/binaryContents")
                        .param("binaryContentIds", file.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(file.getId().toString()))
                .andExpect(jsonPath("$[0].bytes").doesNotExist())
                .andExpect(jsonPath("$[0].downloadUrl").value("/api/binaryContents/" + file.getId() + "/download"));
        verify(files, never()).findById(any());
        verify(files, never()).findAllByIdIn(any());
    }

    @Test
    void removedRoutesReturn404WithoutCallingServices() throws Exception {
        for (String path : List.of("/api/user/findAll", "/api/binaryContent/find",
                "/api/binary-contents", "/api/binary-contents/11111111-1111-4111-8111-111111111111")) {
            mvc.perform(get(path)).andExpect(status().isNotFound());
        }
        verifyNoInteractions(users, files);
    }
}
