package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentIOException;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BasicBinaryContentServiceTest {
    @Mock private BinaryContentRepository repository;
    @Mock private BinaryContentMapper mapper;
    @Mock private BinaryContentStorage storage;
    @InjectMocks private BasicBinaryContentService service;
    @Captor private ArgumentCaptor<BinaryContent> captor;
    private final UUID id = UUID.randomUUID();
    private final byte[] bytes = {1, 2, 3};

    private BinaryContentCreateRequest request() {
        return new BinaryContentCreateRequest("sample.png", "image/png", bytes);
    }

    private BinaryContentDto dto() {
        return new BinaryContentDto(id, "sample.png", 3L, "image/png");
    }

    private void stubSaveWithGeneratedId() {
        when(repository.save(any(BinaryContent.class))).thenAnswer(invocation -> {
            BinaryContent content = invocation.getArgument(0);
            ReflectionTestUtils.setField(content, "id", id);
            return content;
        });
    }

    @Test
    @DisplayName("메타데이터 저장 후 생성된 ID로 파일 바이트를 저장한다")
    void createSavesMetadataBeforeBytes() {
        stubSaveWithGeneratedId();
        BinaryContentDto expected = dto();
        when(mapper.toDto(any(BinaryContent.class))).thenReturn(expected);

        assertThat(service.create(request())).isSameAs(expected);

        InOrder order = inOrder(repository, storage, mapper);
        order.verify(repository).save(captor.capture());
        BinaryContent saved = captor.getValue();
        assertThat(saved.getFileName()).isEqualTo("sample.png");
        assertThat(saved.getSize()).isEqualTo(3L);
        assertThat(saved.getContentType()).isEqualTo("image/png");
        order.verify(storage).put(id, bytes);
        order.verify(mapper).toDto(saved);
    }

    @Test
    @DisplayName("메타데이터 저장 실패 시 파일 저장소에 접근하지 않는다")
    void createPropagatesMetadataSaveFailure() {
        DataAccessResourceFailureException failure = new DataAccessResourceFailureException("save failed");
        when(repository.save(any(BinaryContent.class))).thenThrow(failure);
        assertThatThrownBy(() -> service.create(request())).isSameAs(failure);
        verifyNoInteractions(storage, mapper);
    }

    @Test
    @DisplayName("파일 저장 실패 시 같은 예외를 전달하고 DTO를 만들지 않는다")
    void createPropagatesStorageFailure() {
        stubSaveWithGeneratedId();
        BinaryContentIOException failure = new BinaryContentIOException(new IOException("disk full"));
        when(storage.put(id, bytes)).thenThrow(failure);
        assertThatThrownBy(() -> service.create(request())).isSameAs(failure);
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("파일 메타데이터 조회는 매핑한 DTO를 반환한다")
    void findReturnsMappedContent() {
        BinaryContent content = new BinaryContent("sample.png", 3L, "image/png");
        BinaryContentDto expected = dto();
        when(repository.findById(id)).thenReturn(Optional.of(content));
        when(mapper.toDto(content)).thenReturn(expected);
        assertThat(service.find(id)).isSameAs(expected);
    }

    @Test
    @DisplayName("없는 파일 메타데이터 조회는 예외를 반환한다")
    void findRejectsMissingContent() {
        when(repository.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.find(id)).isInstanceOf(BinaryContentNotFoundException.class);
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("ID 목록으로 조회한 파일 메타데이터를 DTO로 변환한다")
    void findAllByIdInMapsContents() {
        BinaryContent content = new BinaryContent("sample.png", 3L, "image/png");
        BinaryContentDto expected = dto();
        when(repository.findAllById(List.of(id))).thenReturn(List.of(content));
        when(mapper.toDto(content)).thenReturn(expected);
        assertThat(service.findAllByIdIn(List.of(id))).containsExactly(expected);
    }

    @Test
    @DisplayName("조회한 파일 메타데이터가 없으면 빈 목록을 반환한다")
    void findAllByIdInReturnsEmptyList() {
        when(repository.findAllById(List.of(id))).thenReturn(List.of());
        assertThat(service.findAllByIdIn(List.of(id))).isEmpty();
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("존재하는 파일 메타데이터는 ID로 삭제한다")
    void deleteRemovesExistingContent() {
        when(repository.existsById(id)).thenReturn(true);
        service.delete(id);
        verify(repository).deleteById(id);
    }

    @Test
    @DisplayName("없는 파일 메타데이터 삭제는 예외를 반환한다")
    void deleteRejectsMissingContent() {
        when(repository.existsById(id)).thenReturn(false);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(BinaryContentNotFoundException.class);
        verify(repository, never()).deleteById(any());
    }
}
