package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.NoSuchElementException;
import java.util.UUID;

import jakarta.annotation.PostConstruct;

@Component
// discodeit.storage.type 값이 local 인 경우에만 Bean으로 등록되어야 합니다.
@ConditionalOnProperty(name = "discodeit.storage.type", havingValue = "local")
public class LocalBinaryContentStorage implements BinaryContentStorage{

  private final Path root;

  public LocalBinaryContentStorage(
          @Value("${discodeit.storage.local.root-path}") String rootPath
  ) {
    this.root = Paths.get(rootPath);
  }

  @PostConstruct // Spring이 빈을 생성하고 의존성 주입 후 자동 호출 ( = init 실행)
  public void init() {
    try {
      // 저장 폴더와 필요한 상위 폴더 생성 (있으면 그대로 사용)
      Files.createDirectories(root);
    } catch (IOException e) {
      // 폴더를 준비할 수 없으면 Bean 초기화 실패
      throw new UncheckedIOException("파일 저장 폴더를 만들 수 없습니다. " + root, e);
    }
  }

  @Override
  public UUID put(UUID binaryContentId, byte[] bytes) {
    try {
      // 같은 UUID를 파일명으로 사용해 실제 바이트를 저장
      Files.write(resolvePath(binaryContentId), bytes);
      return binaryContentId;
    } catch (IOException e) {
      throw new UncheckedIOException("파일을 저장할 수 없습니다: " + binaryContentId, e);
    }
  }

  @Override
  public InputStream get(UUID binaryContentId) {
    try {
      // 파일 전체를 배열에 담는 대신, 호출자가 순서대로 읽을 수 있게 열어주기
      return Files.newInputStream(resolvePath(binaryContentId));
    } catch (NoSuchFileException e) {
      throw new NoSuchElementException("파일을 찾을 수 없습니다: " + binaryContentId, e);
    } catch (IOException e) {
      throw new UncheckedIOException("파일을 읽을 수 없습니다: " + binaryContentId, e);
    }
  }

  @Override
  // Resource : spring이 읽을 수 있는 데이터에 접근하는 방법을 가진 인터페이스 (대표 : inputStream)
  public ResponseEntity<Resource> download(BinaryContentDto dto) {
    // contentDisposition : 헤더를 만드는 역할
    // attachment : 브라우저에 다운로드로 처리 명령
    // filename : 사용자에게 보여줄 파일명 지정
    ContentDisposition disposition = ContentDisposition.attachment()
            .filename(dto.fileName(), StandardCharsets.UTF_8)
            .build();

    // 파일 유형이 없으면 일반 바이너리 데이터로 응답
    MediaType contentType = dto.contentType() == null
            ? MediaType.APPLICATION_OCTET_STREAM
            : MediaType.parseMediaType(dto.contentType());

    return ResponseEntity.ok()
            .contentType(contentType) // 파일의 MIME 타입
            .contentLength(dto.size()) // 파일 크기 (바이트)
            .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
            // Spring MVC가 스트림을 읽어서 HTTP 응답 본문으로 보내기
            .body(new InputStreamResource(get(dto.id())));
  }

  // 파일 이름 붙이기
  private Path resolvePath(UUID binaryContentId) {
    // 저장, 조회 모두 같은 경로 규칙 사용
    return root.resolve(binaryContentId.toString());
  }
}
