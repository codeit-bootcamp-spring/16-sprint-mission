package com.sprint.mission.discodeit.sprint7.exception;

import com.sprint.mission.discodeit.controller.ChannelController;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.mapper.ChannelMapperImpl;
import com.sprint.mission.discodeit.mapper.UserMapperImpl;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.service.basic.BasicChannelService;
import com.sprint.mission.discodeit.service.basic.UserDtoReader;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class PrivateChannelCreationTest {
    private final ChannelRepository channels = mock(ChannelRepository.class);
    private final ReadStatusRepository statuses = mock(ReadStatusRepository.class);
    private final MessageRepository messages = mock(MessageRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final UserDtoReader userDtoReader = new UserDtoReader(users, new UserMapperImpl(new BinaryContentMapperImpl()));
    private final BasicChannelService service = new BasicChannelService(channels, statuses, messages,
            users, mock(MessageService.class), userDtoReader, new ChannelMapperImpl());
    private final MockMvc mvc = standaloneSetup(new ChannelController(service))
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void rejectsOneDistinctParticipantBeforeQueryingTheDatabase() throws Exception {
        UUID userId = UUID.randomUUID();
        for (String participantIds : List.of("\"%s\"".formatted(userId), "\"%s\",\"%s\"".formatted(userId, userId))) {
            mvc.perform(post("/api/channels/private").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"participantIds\":[%s]}".formatted(participantIds)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_MIN_PARTICIPANTS"))
                    .andExpect(jsonPath("$.message").value("비공개 채널에는 서로 다른 사용자 2명 이상이 필요합니다."));
        }
        verifyNoInteractions(users, channels, statuses);
    }

    @Test
    void privateChannelCreationReturns404ForMissingParticipant() throws Exception {
        var user = new User("reader", "reader@example.com", "password");
        UUID missing = UUID.randomUUID();
        var ids = List.of(user.getId(), missing);
        when(users.findAllById(ids)).thenReturn(List.of(user));

        mvc.perform(post("/api/channels/private").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"participantIds":["%s","%s","%s"]}
                                """.formatted(user.getId(), missing, user.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("참여자를 찾을 수 없습니다: " + missing));
        verify(users).findAllById(ids);
        verifyNoMoreInteractions(users);
        verifyNoInteractions(channels, statuses);
    }
}
