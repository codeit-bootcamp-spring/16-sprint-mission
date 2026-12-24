package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.controller.ChannelController;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.exception.channel.ChannelException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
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

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class ChannelListQueryTest {
    private final ChannelRepository channels = mock(ChannelRepository.class);
    private final ReadStatusRepository statuses = mock(ReadStatusRepository.class);
    private final MessageRepository messages = mock(MessageRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final UserDtoReader userDtoReader = new UserDtoReader(users, new UserMapperImpl(new BinaryContentMapperImpl()));
    private final BasicChannelService service = new BasicChannelService(channels, statuses, messages,
            users, mock(MessageService.class), userDtoReader, new ChannelMapperImpl());

    @Test
    void rejectsOneDistinctParticipantBeforeQueryingTheDatabase() throws Exception {
        UUID userId = UUID.randomUUID();
        var mvc = standaloneSetup(new ChannelController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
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

        var mvc = standaloneSetup(new ChannelController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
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

    @Test
    void batchesLatestTimesAndParticipantsForVisibleChannels() {
        var user = new User("reader", "reader@example.com", "password");
        var publicChannel = new Channel("public", "test");
        var privateChannel = new Channel(ChannelType.PRIVATE, null, null);
        var participant = mock(ReadStatusRepository.ChannelParticipant.class);
        when(participant.getChannelId()).thenReturn(privateChannel.getId());
        when(participant.getUserId()).thenReturn(user.getId());
        var channelIds = List.of(publicChannel.getId(), privateChannel.getId());
        var latest = mock(MessageRepository.LatestMessage.class);
        when(latest.getChannelId()).thenReturn(publicChannel.getId());
        when(latest.getCreatedAt()).thenReturn(Instant.EPOCH);
        when(channels.findAllByType(ChannelType.PUBLIC)).thenReturn(List.of(publicChannel));
        when(statuses.findChannelsByUserId(user.getId())).thenReturn(List.of(privateChannel));
        when(statuses.findParticipantsByChannelIds(List.of(privateChannel.getId()))).thenReturn(List.of(participant));
        when(messages.findLatestByChannelIds(argThat(ids -> List.copyOf(ids).equals(channelIds))))
                .thenReturn(List.of(latest));

        var summary = mock(UserRepository.UserSummary.class);
        when(summary.getId()).thenReturn(user.getId());
        when(summary.getUsername()).thenReturn(user.getUsername());
        when(users.findSummariesByIds(List.of(user.getId()))).thenReturn(List.of(summary));

        var result = service.findAllByUserId(user.getId());

        assertEquals(channelIds, result.stream().map(channel -> channel.id()).toList());
        assertEquals(Instant.EPOCH, result.get(0).lastMessageAt());
        assertNull(result.get(1).lastMessageAt());
        assertEquals(List.of(user.getId()), result.get(1).participantUserIds());
        verify(messages).findLatestByChannelIds(anyCollection());
        verifyNoMoreInteractions(messages);
        verify(channels, never()).findAll();
        verify(statuses, never()).findAll();
    }

    @Test
    void emptyChannelListDoesNotLoadMessages() {
        assertTrue(service.findAllByUserId(UUID.randomUUID()).isEmpty());
        verifyNoInteractions(messages);
    }
}
