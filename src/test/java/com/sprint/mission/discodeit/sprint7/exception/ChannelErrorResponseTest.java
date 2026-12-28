package com.sprint.mission.discodeit.sprint7.exception;

import com.sprint.mission.discodeit.controller.ChannelController;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.exception.channel.ChannelException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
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

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class ChannelErrorResponseTest {
    private final ChannelRepository channels = mock(ChannelRepository.class);
    private final ReadStatusRepository statuses = mock(ReadStatusRepository.class);
    private final MessageRepository messages = mock(MessageRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final UserDtoReader userDtoReader = new UserDtoReader(users, new UserMapperImpl(new BinaryContentMapperImpl()));
    private final BasicChannelService service = new BasicChannelService(channels, statuses, messages,
            users, mock(MessageService.class), userDtoReader, new ChannelMapperImpl());

    @Test
    void privateChannelUpdateKeepsBadRequestErrorContract() throws Exception {
        var channel = new Channel(ChannelType.PRIVATE, null, null);
        when(channels.findById(channel.getId())).thenReturn(Optional.of(channel));

        var mvc = standaloneSetup(new ChannelController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(patch("/api/channels/{channelId}", channel.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newName\":\"updated\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRIVATE_CHANNEL_UPDATE"))
                .andExpect(jsonPath("$.message").value("비공개 채널은 수정할 수 없습니다."))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(result -> jsonPath("$.traceId")
                        .value(result.getResponse().getHeader("X-Trace-Id")).match(result))
                .andExpect(jsonPath("$.exceptionType").value("PrivateChannelUpdateException"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.channelId").value(channel.getId().toString()))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(result -> {
                    var exception = assertInstanceOf(PrivateChannelUpdateException.class,
                            result.getResolvedException());
                    assertInstanceOf(ChannelException.class, exception);
                    assertEquals(Map.of("channelId", channel.getId()), exception.getDetails());
                    assertNotNull(exception.getTimestamp());
                });
        verify(channels).findById(channel.getId());
        verifyNoMoreInteractions(channels);
    }

    @Test
    void missingChannelUpdateKeepsNotFoundErrorContract() throws Exception {
        UUID channelId = UUID.randomUUID();
        when(channels.findById(channelId)).thenReturn(Optional.empty());

        var mvc = standaloneSetup(new ChannelController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(patch("/api/channels/{channelId}", channelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newName\":\"updated\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("채널을 찾을 수 없습니다: " + channelId))
                .andExpect(jsonPath("$.exceptionType").value("ChannelNotFoundException"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.details.channelId").value(channelId.toString()))
                .andExpect(result -> {
                    var exception = assertInstanceOf(ChannelNotFoundException.class, result.getResolvedException());
                    assertEquals(Map.of("channelId", channelId), exception.getDetails());
                });
        verify(channels).findById(channelId);
        verifyNoMoreInteractions(channels);
    }
}
