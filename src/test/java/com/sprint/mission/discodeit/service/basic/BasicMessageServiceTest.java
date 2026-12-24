package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.cursor.MessageCursor;
import com.sprint.mission.discodeit.dto.request.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.message.DeleteMessageNotFoundException;
import com.sprint.mission.discodeit.exception.message.InvalidCursorPageException;
import com.sprint.mission.discodeit.exception.message.MessageAccessDeniedException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.*;

/**
 * 메시지 작성 권한, 수정과 삭제 순서, 커서 기반 조회를 검증합니다.
 * 실제 데이터베이스 없이 저장소의 반환값을 지정해 페이지 경계 상황을 재현합니다.
 */
@DisplayName("메시지 서비스 단위 테스트")
@ExtendWith(MockitoExtension.class)
class BasicMessageServiceTest {

    // 저장소와 Mapper는 Mock으로 대체하고 실제 서비스의 판단과 호출을 검증한다.
    @Mock MessageRepository messages;
    @Mock UserRepository users;
    @Mock ChannelRepository channels;
    @Mock ReadStatusRepository statuses;
    @Mock BinaryContentWriter writer;
    @Mock MessageMapper mapper;
    @InjectMocks BasicMessageService service;

    private final UUID authorId = UUID.randomUUID();
    private final UUID channelId = UUID.randomUUID();
    private final UUID messageId = UUID.randomUUID();
    private final User author = new User("mina", "mina@example.org", "hash", null);
    private final Channel channel = new Channel("general", "공지");
    private final Message message = new Message("hello", author, channel, List.of());
    private final Instant time = Instant.parse("2026-01-01T00:00:00Z");

    /**
     * 메시지 생성, 수정, 조회 테스트에 사용할 응답을 만듭니다.
     *
     * @param id 응답에 담을 메시지 ID
     * @param content 응답에 담을 본문
     * @return 테스트에서 정한 시각과 채널 ID를 사용하는 메시지 DTO
     */
    private MessageDto dto(UUID id, String content) {
        return new MessageDto(id, time, null, content, channelId, null, List.of());
    }

    /**
     * 저장 메서드에 전달된 메시지가 조회한 작성자와 채널을 참조하고 요청한 본문을 담고 있는지 확인합니다.
     */
    @Test
    @DisplayName("공개 채널에 작성자와 본문을 연결해 메시지를 저장한다")
    void createMessage_savesAuthorAndContentInPublicChannel() {
        // Given — 작성자와 공개 채널이 존재하며 저장 결과를 Mapper가 DTO로 변환하도록 설정한다.
        MessageCreateRequest request = new MessageCreateRequest("hello", authorId, channelId);
        given(users.findById(authorId)).willReturn(Optional.of(author));
        given(channels.findById(channelId)).willReturn(Optional.of(channel));
        given(messages.save(any(Message.class))).willReturn(message);
        MessageDto expected = dto(messageId, "hello");
        given(mapper.toDto(message)).willReturn(expected);

        // When — 첨부파일 없이 본문만 전송한다.
        MessageDto result = service.createMessage(request, List.of());

        // Then — save의 반환값은 미리 정했으므로 서비스가 만든 실제 저장 인자는 captor로 확인한다.
        ArgumentCaptor<Message> saved = ArgumentCaptor.forClass(Message.class);
        then(messages).should().save(saved.capture());
        // isSameAs는 조회한 작성자 및 채널과 동일한 인스턴스인지 확인한다.
        assertThat(saved.getValue().getAuthor()).isSameAs(author);
        assertThat(saved.getValue().getChannel()).isSameAs(channel);
        assertThat(saved.getValue().getContent()).isEqualTo("hello");
        assertThat(result).isEqualTo(expected);
    }

    /**
     * 작성자와 채널이 모두 존재해도 참여 관계를 나타내는 읽음 상태가 없으면 접근을 거절하는지 확인합니다.
     */
    @Test
    @DisplayName("비공개 채널에 참여하지 않은 사용자는 메시지를 보낼 수 없다")
    void createMessage_rejectsNonMemberOfPrivateChannel() {
        // Given — 작성자와 비공개 채널은 존재하지만 두 ID에 해당하는 읽음 상태가 없어 참여자가 아니다.
        Channel privateChannel = Channel.createPrivateChannel();
        ReflectionTestUtils.setField(author, "id", authorId);
        ReflectionTestUtils.setField(privateChannel, "id", channelId);
        MessageCreateRequest request = new MessageCreateRequest("hello", authorId, channelId);
        given(users.findById(authorId)).willReturn(Optional.of(author));
        given(channels.findById(channelId)).willReturn(Optional.of(privateChannel));
        given(statuses.findByUser_IdAndChannel_Id(authorId, channelId)).willReturn(Optional.empty());

        // When — 비참여자가 메시지 전송을 시도한다.
        assertThatThrownBy(() -> service.createMessage(request, List.of()))
                // Then — 접근 거부 예외가 발생하고 메시지와 파일 저장은 실행되지 않아야 한다.
                .isInstanceOf(MessageAccessDeniedException.class);
        then(messages).should(never()).save(any());
        then(writer).shouldHaveNoInteractions();
    }

    /**
     * 수정 시각이 응답에 반영될 수 있도록 본문 변경 후 {@code flush()}가 DTO 변환보다 먼저 호출되는지 확인합니다.
     */
    @Test
    @DisplayName("본문을 수정하면 변경 사항을 반영한 뒤 응답을 만든다")
    void updateMessage_flushesChangesBeforeMappingResponse() {
        // Given — 수정 대상과 변경 후 Mapper가 반환할 DTO를 준비한다.
        given(messages.findById(messageId)).willReturn(Optional.of(message));
        MessageDto expected = dto(messageId, "changed");
        given(mapper.toDto(message)).willReturn(expected);

        // When — 기존 메시지와 다른 본문으로 수정을 요청한다.
        MessageDto result = service.updateMessage(messageId, new MessageUpdateRequest("changed"));

        // Then — 실제 엔티티의 변경과 서비스의 반환값을 각각 확인한다.
        assertThat(message.getContent()).isEqualTo("changed");
        assertThat(result).isEqualTo(expected);
        // 수정 시각이 DTO에 반영될 수 있도록 flush가 변환보다 먼저 호출되는지 검사한다.
        InOrder order = inOrder(messages, mapper);
        then(messages).should(order).flush();
        then(mapper).should(order).toDto(message);
    }

    /**
     * 메시지 조회 실패로 수정 요청이 중단되면 {@code flush()}가 호출되지 않는지 확인합니다.
     */
    @Test
    @DisplayName("수정할 메시지가 없으면 변경 사항을 반영하지 않는다")
    void updateMessage_skipsFlushWhenMessageIsMissing() {
        // Given — 조회한 ID에 해당하는 메시지가 없는 상황이다.
        given(messages.findById(messageId)).willReturn(Optional.empty());
        MessageUpdateRequest request = new MessageUpdateRequest("changed");

        // When — 존재하지 않는 메시지의 본문을 수정한다.
        assertThatThrownBy(() -> service.updateMessage(messageId, request))
                // Then — 조회 예외가 발생하고 변경 사항을 반영하는 flush는 호출되지 않아야 한다.
                .isInstanceOf(MessageNotFoundException.class);
        then(messages).should(never()).flush();
    }

    /**
     * 트랜잭션 동기화를 직접 활성화해 삭제 요청과 콜백 한 건의 등록을 확인합니다.
     * 실제 커밋과 콜백 실행은 검증 범위에서 제외합니다.
     */
    @Test
    @DisplayName("메시지를 삭제하면 커밋 후 실행할 콜백을 등록한다")
    void deleteMessage_registersAfterCommitCallback() {
        // Given — 삭제할 메시지를 준비하고 현재 스레드에서 트랜잭션 동기화를 활성화한다.
        given(messages.findById(messageId)).willReturn(Optional.of(message));
        TransactionSynchronizationManager.initSynchronization();
        try {
            // When — 메시지 삭제를 요청한다.
            service.deleteMessage(messageId);

            // Then — 삭제 호출과 콜백 한 건의 등록을 확인한다. 실제 커밋이나 콜백 실행은 검증 범위에 포함되지 않는다.
            then(messages).should().delete(message);
            assertThat(TransactionSynchronizationManager.getSynchronizations()).hasSize(1);
        } finally {
            // 검증이 실패해도 다음 테스트에 영향을 주지 않도록 finally에서 동기화 상태를 해제한다.
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    /**
     * 대상 조회에 실패하면 {@code DeleteMessageNotFoundException}이 발생하고 저장소에 삭제를 요청하지 않는지 확인합니다.
     */
    @Test
    @DisplayName("삭제할 메시지가 없으면 삭제 전용 예외가 발생한다")
    void deleteMessage_skipsDeletionWhenMessageIsMissing() {
        // Given — 삭제 대상 조회 결과를 빈 Optional로 설정한다.
        given(messages.findById(messageId)).willReturn(Optional.empty());

        // When — 존재하지 않는 메시지를 삭제한다.
        assertThatThrownBy(() -> service.deleteMessage(messageId))
                // Then — 삭제 전용 예외가 발생하며 Repository의 delete는 호출되지 않아야 한다.
                .isInstanceOf(DeleteMessageNotFoundException.class);
        then(messages).should(never()).delete(any());
    }

    /**
     * 생성 시각과 ID를 함께 사용해 조회한 결과를 DTO로 변환한 뒤에도 메시지 내용과 {@code hasNext()} 값이 유지되는지 확인합니다.
     */
    @Test
    @DisplayName("복합 커서로 조회하면 다음 페이지 여부가 유지된다")
    void findAllByChannelId_returnsSliceWithNextPageFlagForCompositeCursor() {
        // Given — 이전 페이지의 마지막 시각과 ID를 커서로 사용한다. 같은 시각의 메시지는 ID 내림차순으로 구분한다.
        MessageCursor cursor = new MessageCursor(time, UUID.randomUUID());
        PageRequest sorted = PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        given(channels.existsById(channelId)).willReturn(true);
        given(messages.findAllByChannelIdWithCursor(channelId, time, cursor.id(), sorted))
                .willReturn(new SliceImpl<>(List.of(message), sorted, true));
        MessageDto expected = dto(messageId, "hello");
        given(mapper.toDto(message)).willReturn(expected);

        // When — 정렬 조건을 생략하고 커서 다음 메시지 한 건을 요청한다.
        Slice<MessageDto> result = service.findAllByChannelId(channelId, cursor, PageRequest.of(0, 1));

        // Then — DTO 변환 이후에도 Slice의 내용과 다음 페이지가 있다는 정보가 유지되어야 한다.
        assertThat(result.getContent()).containsExactly(expected);
        assertThat(result.hasNext()).isTrue();
    }

    /**
     * 날짜만으로 다음 페이지를 요청하면 같은 시각의 메시지를 건너뛸 수 있습니다.
     * 한 건을 요청해도 경계에 걸친 두 건을 모두 반환하는지 확인합니다.
     */
    @ParameterizedTest(name = "더 오래된 메시지 존재 여부 = {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("첫 페이지의 마지막 메시지와 생성 시각이 같은 메시지도 함께 반환한다")
    void findAllByChannelId_includesAllMessagesAtFirstPageBoundary(boolean hasOlderMessages) {
        // Given — 생성 시각이 같은 두 메시지를 준비한다. 한 건씩 조회하면 두 번째 메시지가 페이지 경계에 걸린다.
        Message next = new Message("next", author, channel, List.of());
        ReflectionTestUtils.setField(message, "id", messageId);
        ReflectionTestUtils.setField(message, "createdAt", time);
        ReflectionTestUtils.setField(next, "createdAt", time);
        PageRequest sorted = PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        given(channels.existsById(channelId)).willReturn(true);
        given(messages.findAllByChannel_Id(channelId, sorted))
                .willReturn(new SliceImpl<>(List.of(message), sorted, true));
        // 첫 조회에서 남은 한 건은 마지막 시각과 ID를 함께 사용하는 추가 조회에서 반환하도록 설정한다.
        given(messages.findRemainingAtBoundary(channelId, time, messageId))
                .willReturn(List.of(next));
        given(messages.existsByChannel_IdAndCreatedAtLessThan(channelId, time)).willReturn(hasOlderMessages);
        MessageDto firstDto = dto(messageId, "hello");
        MessageDto nextDto = dto(UUID.randomUUID(), "next");
        given(mapper.toDto(message)).willReturn(firstDto);
        given(mapper.toDto(next)).willReturn(nextDto);

        // When — 커서 없이 첫 페이지를 한 건만 요청한다.
        Slice<MessageDto> result = service.findAllByChannelId(channelId, null, PageRequest.of(0, 1));

        // Then — 다음 날짜형 커서가 같은 시각을 건너뛰므로 두 건을 모두 담고 더 오래된 메시지가 있을 때만 다음 페이지를 표시한다.
        assertThat(result.getContent()).containsExactly(firstDto, nextDto);
        assertThat(result.hasNext()).isEqualTo(hasOlderMessages);
    }

    /** 경계에 중복이 없으면 기존 Slice의 다음 페이지 정보를 그대로 사용합니다. */
    @Test
    @DisplayName("경계 시각에 남은 메시지가 없으면 별도 존재 조회 없이 다음 페이지를 유지한다")
    void findAllByChannelId_preservesNextPageWithoutTies() {
        // Given — 다음 메시지는 현재 페이지의 마지막 메시지보다 오래됐다.
        ReflectionTestUtils.setField(message, "id", messageId);
        ReflectionTestUtils.setField(message, "createdAt", time);
        PageRequest sorted = PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        given(channels.existsById(channelId)).willReturn(true);
        given(messages.findAllByChannel_Id(channelId, sorted))
                .willReturn(new SliceImpl<>(List.of(message), sorted, true));
        given(messages.findRemainingAtBoundary(channelId, time, messageId)).willReturn(List.of());
        given(mapper.toDto(message)).willReturn(dto(messageId, "hello"));

        // When — 첫 페이지를 조회한다.
        Slice<MessageDto> result = service.findAllByChannelId(channelId, null, PageRequest.of(0, 1));

        // Then — 다음 페이지에 속한 메시지를 추가로 읽지 않는다.
        assertThat(result.getNumberOfElements()).isOne();
        assertThat(result.hasNext()).isTrue();
        then(messages).should(never()).existsByChannel_IdAndCreatedAtLessThan(any(), any());
    }

    /**
     * 커서와 페이지 오프셋이 중복 적용되지 않도록 잘못된 요청을 저장소 호출 전에 거절하는지 확인합니다.
     */
    @Test
    @DisplayName("커서를 사용할 때 페이지 번호가 0이 아니면 조회를 거절한다")
    void findAllByChannelId_rejectsCursorWithNonzeroPage() {
        // Given — 채널은 존재하고 커서로 이미 조회 시작 위치를 지정한 상황이다.
        given(channels.existsById(channelId)).willReturn(true);
        MessageCursor cursor = new MessageCursor(time, messageId);

        // When — 커서와 함께 두 번째 페이지를 요청한다. 페이지 번호는 0부터 시작한다.
        assertThatThrownBy(() -> service.findAllByChannelId(channelId, cursor, PageRequest.of(1, 10)))
                // Then — 커서와 오프셋의 중복 적용을 막기 위해 메시지 조회 전에 예외가 발생해야 한다.
                .isInstanceOf(InvalidCursorPageException.class);
        then(messages).shouldHaveNoInteractions();
    }
}
