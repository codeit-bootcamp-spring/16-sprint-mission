package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicBinaryContentService implements BinaryContentService {

  private final BinaryContentRepository binaryContentRepository;
  private final BinaryContentMapper binaryContentMapper;
  private final BinaryContentStorage binaryContentStorage;

  @Override
  @Transactional
  public BinaryContent create(BinaryContentCreateRequest request) {
    byte[] bytes = request.bytes(); // 배열로 되어있는 byte

    BinaryContent binaryContent = new BinaryContent(
            request.fileName(),
            (long) bytes.length,
            request.contentType()
    );

    // 파일명, 크기, 타입 저장
    BinaryContent savedContent = binaryContentRepository.save(binaryContent);
    // 저장한 파일명과 동일한 UUID로 실제 데이터 저장
    binaryContentStorage.put(savedContent.getId(), bytes);
    return savedContent;
  }

  @Override
  public BinaryContentDto find(UUID binaryContentId) {
    BinaryContent binaryContent = binaryContentRepository.findById(binaryContentId)
            .orElseThrow(() -> new NoSuchElementException(
                    "BinaryContent with id " + binaryContentId + " not found"));

    return binaryContentMapper.toDto(
            binaryContent,
            readBytes(binaryContent)
    );
  }

  @Override
  public List<BinaryContentDto> findAllById(List<UUID> binaryContentIds) {
    return binaryContentRepository.findAllById(binaryContentIds)
            .stream()
            .map(binaryContent -> binaryContentMapper.toDto(
                    binaryContent,
                    readBytes(binaryContent))
            )
            .toList();
  }

  @Override
  @Transactional
  public void delete(UUID binaryContentId) {
    if (!binaryContentRepository.existsById(binaryContentId)) {
      throw new NoSuchElementException("BinaryContent with id " + binaryContentId + " not found");
    }
    binaryContentRepository.deleteById(binaryContentId);
  }

  protected byte[] readBytes(BinaryContent binaryContent) {
    try (InputStream stream = binaryContentStorage.get(binaryContent.getId())) {
      return stream.readAllBytes();
    } catch (IOException e) {
      throw new UncheckedIOException(
              "파일을 읽을 수 없습니다: " + binaryContent.getId(), e);
    }
  }
}
