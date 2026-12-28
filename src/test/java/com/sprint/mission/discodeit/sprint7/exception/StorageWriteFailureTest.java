package com.sprint.mission.discodeit.sprint7.exception;

import com.sprint.mission.discodeit.controller.MultipartJsonPartConverter;
import com.sprint.mission.discodeit.controller.UserController;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import tools.jackson.databind.json.JsonMapper;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.basic.BasicBinaryContentService;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.storage.LocalBinaryContentStorage;
import com.sprint.mission.discodeit.service.UserStatusService;
import com.sprint.mission.discodeit.service.basic.BasicUserService;
import com.sprint.mission.discodeit.service.basic.AccountPasswords;
import com.sprint.mission.discodeit.service.basic.UserDtoReader;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockPart;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class StorageWriteFailureTest {

    @Test
    void returns500WhenProfileCannotBeSaved() throws Exception {
        var binaryRepository = mock(BinaryContentRepository.class);
        var storage = mock(LocalBinaryContentStorage.class);
        doThrow(new IllegalStateException("write failed")).when(storage).put(any(), any());
        var binaryService = new BasicBinaryContentService(binaryRepository, storage, new BinaryContentMapperImpl());
        var userService = new BasicUserService(mock(UserRepository.class), binaryService,
                mock(UserDtoReader.class), mock(UserMapper.class), new AccountPasswords());
        var mvc = standaloneSetup(new UserController(
                userService,
                mock(UserStatusService.class)
        ))
                .setMessageConverters(new MultipartJsonPartConverter(JsonMapper.builder().build()),
                        new JacksonJsonHttpMessageConverter())
                .setControllerAdvice(new GlobalExceptionHandler()).build();

        var user = new MockPart(
                "userCreateRequest",
                """
                {
                  "username": "storage-write-test",
                  "email": "storage-write-test@example.com",
                  "password": "test1234"
                }
                """.getBytes(StandardCharsets.UTF_8)
        );

        // 이번에는 getBytes()가 성공하도록 읽을 수 있는 테스트 데이터를 보냅니다.
        var profile = new MockMultipartFile(
                "profile", "avatar.png", "image/png", new byte[]{1}
        );

        mvc.perform(multipart("/api/users").part(user).file(profile))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message")
                        .value("저장소에서 데이터를 처리하지 못했습니다."));
    }
}
