package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BasicBinaryContentServiceTest {

    @Mock
    private BinaryContentRepository binaryContentRepository;
    @Mock
    private BinaryContentMapper binaryContentMapper;
    @Mock
    private BinaryContentStorage binaryContentStorage;

    @InjectMocks
    private BasicBinaryContentService binaryContentService;

    private final UUID binaryContentId = UUID.randomUUID();
    private final BinaryContent binaryContent = new BinaryContent("file.txt", 4L, "text/plain");
    private final BinaryContentDto binaryContentDto =
            new BinaryContentDto(binaryContentId, "file.txt", 4L, "text/plain");

    @Test
    @DisplayName("create 성공: 메타데이터와 파일을 함께 저장한다")
    void create_success() {
        // given
        byte[] bytes = "file".getBytes();
        given(binaryContentMapper.toDto(any(BinaryContent.class))).willReturn(binaryContentDto);

        // when
        BinaryContentDto result = binaryContentService.create(
                new BinaryContentCreateRequest("file.txt", "text/plain", bytes));

        // then
        assertThat(result).isEqualTo(binaryContentDto);
        then(binaryContentRepository).should().save(any(BinaryContent.class));
        then(binaryContentStorage).should().put(any(), eq(bytes));
    }

    @Test
    @DisplayName("find 성공: 파일 정보를 조회한다")
    void find_success() {
        // given
        given(binaryContentRepository.findById(binaryContentId))
                .willReturn(Optional.of(binaryContent));
        given(binaryContentMapper.toDto(binaryContent)).willReturn(binaryContentDto);

        // when & then
        assertThat(binaryContentService.find(binaryContentId)).isEqualTo(binaryContentDto);
    }

    @Test
    @DisplayName("find 실패: 존재하지 않는 파일이면 예외가 발생한다")
    void find_notFound_fail() {
        // given
        given(binaryContentRepository.findById(binaryContentId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> binaryContentService.find(binaryContentId))
                .isInstanceOf(BinaryContentNotFoundException.class);
    }

    @Test
    @DisplayName("findAllByIdIn 성공: ID 목록에 해당하는 파일 정보를 조회한다")
    void findAllByIdIn_success() {
        // given
        List<UUID> ids = List.of(binaryContentId);
        given(binaryContentRepository.findAllById(ids)).willReturn(List.of(binaryContent));
        given(binaryContentMapper.toDto(binaryContent)).willReturn(binaryContentDto);

        // when & then
        assertThat(binaryContentService.findAllByIdIn(ids)).containsExactly(binaryContentDto);
    }

    @Test
    @DisplayName("delete 성공: 존재하는 파일 정보를 삭제한다")
    void delete_success() {
        // given
        given(binaryContentRepository.existsById(binaryContentId)).willReturn(true);

        // when
        binaryContentService.delete(binaryContentId);

        // then
        then(binaryContentRepository).should().deleteById(binaryContentId);
    }

    @Test
    @DisplayName("delete 실패: 존재하지 않는 파일이면 예외가 발생한다")
    void delete_notFound_fail() {
        // given
        given(binaryContentRepository.existsById(binaryContentId)).willReturn(false);

        // when & then
        assertThatThrownBy(() -> binaryContentService.delete(binaryContentId))
                .isInstanceOf(BinaryContentNotFoundException.class);
        then(binaryContentRepository).should(never()).deleteById(any());
    }
}