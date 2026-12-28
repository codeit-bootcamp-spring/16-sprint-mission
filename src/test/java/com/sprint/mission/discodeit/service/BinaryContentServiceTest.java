package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.response.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.binary.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.exception.binary.BinaryContentStorageException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class BinaryContentServiceTest {

  @Mock
  private BinaryContentRepository repository;

  @Mock
  private BinaryContentStorage storage;

  @Mock
  private BinaryContentMapper mapper;

  @InjectMocks
  private BinaryContentService service;

  private UUID fileId;
  private BinaryContent binaryContent;
  private BinaryContentDto dto;
  private byte[] bytes;

  @BeforeEach
  void setUp() {
    fileId = UUID.randomUUID();
    bytes = "hello".getBytes(StandardCharsets.UTF_8);

    binaryContent = new BinaryContent(
        "test.txt",
        bytes.length,
        "text/plain"
    );

    ReflectionTestUtils.setField(
        binaryContent,
        "id",
        fileId
    );

    dto = new BinaryContentDto(
        fileId,
        "test.txt",
        (long) bytes.length,
        "text/plain"
    );
  }

  @AfterEach
  void clearTransaction() {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.clearSynchronization();
    }

    TransactionSynchronizationManager
        .setActualTransactionActive(false);
  }

  @Test
  void 파일저장_성공() {
    startTransaction();

    MockMultipartFile file = new MockMultipartFile(
        "file",
        "test.txt",
        "text/plain",
        bytes
    );

    mockSave();

    BinaryContent result = service.save(file);

    assertThat(result.getId()).isEqualTo(fileId);
    assertThat(result.getFileName()).isEqualTo("test.txt");
    assertThat(result.getSize()).isEqualTo((long) bytes.length);
    assertThat(result.getContentType()).isEqualTo("text/plain");

    verify(storage).put(fileId, bytes);

    TransactionSynchronizationManager.getSynchronizations()
        .forEach(synchronization ->
            synchronization.afterCompletion(
                TransactionSynchronization.STATUS_COMMITTED
            )
        );

    verify(storage, never()).delete(fileId);
  }

  @Test
  void 파일저장_실패_롤백시파일삭제() {
    startTransaction();

    MockMultipartFile file = new MockMultipartFile(
        "file",
        "test.txt",
        "text/plain",
        bytes
    );

    mockSave();

    given(storage.put(fileId, bytes))
        .willThrow(new IllegalStateException("파일 저장 실패"));

    assertThatThrownBy(() ->
        service.save(file)
    ).isInstanceOf(BinaryContentStorageException.class);

    TransactionSynchronizationManager.getSynchronizations()
        .forEach(synchronization ->
            synchronization.afterCompletion(
                TransactionSynchronization.STATUS_ROLLED_BACK
            )
        );

    verify(storage).delete(fileId);
  }

  @Test
  void 파일조회_성공() {
    given(repository.findById(fileId))
        .willReturn(Optional.of(binaryContent));

    given(mapper.toDto(binaryContent))
        .willReturn(dto);

    BinaryContentDto result = service.find(fileId);

    assertThat(result).isEqualTo(dto);

    verify(repository).findById(fileId);
  }

  @Test
  void 파일조회_실패_없는파일() {
    given(repository.findById(fileId))
        .willReturn(Optional.empty());

    assertThatThrownBy(() ->
        service.find(fileId)
    ).isInstanceOf(BinaryContentNotFoundException.class);
  }

  @Test
  void 파일다운로드_성공() {
    given(repository.findById(fileId))
        .willReturn(Optional.of(binaryContent));

    given(mapper.toDto(binaryContent))
        .willReturn(dto);

    ResponseEntity<Resource> expected =
        ResponseEntity.ok(new ByteArrayResource(bytes));

    given(storage.download(dto))
        .willAnswer(invocation -> expected);

    ResponseEntity<? extends Resource> result =
        service.download(fileId);

    assertThat(result).isEqualTo(expected);

    verify(storage).download(dto);
  }

  @Test
  void 파일다운로드_실패_저장소오류() {
    given(repository.findById(fileId))
        .willReturn(Optional.of(binaryContent));

    given(mapper.toDto(binaryContent))
        .willReturn(dto);

    given(storage.download(dto))
        .willThrow(new IllegalStateException("다운로드 실패"));

    assertThatThrownBy(() ->
        service.download(fileId)
    ).isInstanceOf(BinaryContentStorageException.class);
  }

  @Test
  void 파일삭제_성공_커밋후삭제() {
    startTransaction();

    service.deleteMetadata(binaryContent);

    verify(repository).delete(binaryContent);
    verify(storage, never()).delete(fileId);

    TransactionSynchronizationManager.getSynchronizations()
        .forEach(TransactionSynchronization::afterCommit);

    verify(storage).delete(fileId);
  }

  @Test
  void 파일삭제_실패_트랜잭션없음() {
    assertThatThrownBy(() ->
        service.deleteMetadata(binaryContent)
    ).isInstanceOf(IllegalStateException.class);

    verifyNoInteractions(repository, storage);
  }

  private void startTransaction() {
    TransactionSynchronizationManager
        .setActualTransactionActive(true);

    TransactionSynchronizationManager.initSynchronization();
  }

  private void mockSave() {
    given(repository.save(any(BinaryContent.class)))
        .willAnswer(invocation -> {
          BinaryContent entity = invocation.getArgument(0);

          ReflectionTestUtils.setField(
              entity,
              "id",
              fileId
          );

          return entity;
        });
  }
}