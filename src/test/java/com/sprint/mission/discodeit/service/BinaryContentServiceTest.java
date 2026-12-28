package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentReadException;
import com.sprint.mission.discodeit.fixture.BinaryContentFixture;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.basic.BasicBinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
public class BinaryContentServiceTest {
    @Mock
    private BinaryContentRepository binaryContentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BinaryContentStorage storage;

    @Spy
    private BinaryContentMapper mapper = new BinaryContentMapperImpl();

    @InjectMocks
    private BasicBinaryContentService binaryContentService;

    @Test
    @DisplayName("파일 메타데이터를 저장하고 저장소에 파일을 저장한다")
    void createAndSave_success() throws IOException {
        // given
        MockMultipartFile multipartFile = BinaryContentFixture.createMultipartFile();
        BinaryContent binaryContent = BinaryContentFixture.createBinaryContent();

        given(binaryContentRepository.save(any(BinaryContent.class))).willReturn(binaryContent);

        // when
        BinaryContent result = binaryContentService.createAndSaveEntityFromMultipartFile(multipartFile);

        // then
        ArgumentCaptor<BinaryContent> captor = ArgumentCaptor.forClass(BinaryContent.class);
        then(binaryContentRepository).should().save(captor.capture());

        assertThat(captor.getValue().getFileName()).isEqualTo(multipartFile.getOriginalFilename());
        assertThat(captor.getValue().getSize()).isEqualTo(multipartFile.getSize());
        assertThat(captor.getValue().getContentType()).isEqualTo(multipartFile.getContentType());
        assertThat(result).isSameAs(binaryContent);
        then(storage).should().put(binaryContent.getId(), multipartFile.getBytes());
    }

    @Test
    @DisplayName("파일을 읽지 못하면 저장에 실패한다")
    void createAndSave_fail_readError() throws IOException {
        // given
        MultipartFile file = mock(MultipartFile.class);
        given(file.getOriginalFilename()).willReturn("cat.jpg");
        given(file.getSize()).willReturn(4L);
        given(file.getContentType()).willReturn("image/jpeg");
        given(file.getBytes()).willThrow(new IOException());
        given(binaryContentRepository.save(any(BinaryContent.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // when & then
        assertThatThrownBy(() -> binaryContentService.createAndSaveEntityFromMultipartFile(file))
                .isInstanceOf(BinaryContentReadException.class);

        then(storage).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("ID로 파일 메타데이터를 조회한다")
    void findById_success() {
        // given
        UUID id = UUID.randomUUID();
        given(binaryContentRepository.findById(id))
                .willReturn(Optional.of(createBinaryContent(id)));

        // when
        BinaryContentDto result = binaryContentService.findById(id);

        // then
        assertThat(result.id()).isEqualTo(id);
        assertThat(result.fileName()).isEqualTo("cat.jpg");
    }

    @Test
    @DisplayName("존재하지 않는 파일 조회에 실패한다")
    void findById_fail_notFound() {
        // given
        UUID id = UUID.randomUUID();
        given(binaryContentRepository.findById(id)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> binaryContentService.findById(id))
                .isInstanceOf(BinaryContentNotFoundException.class);
    }

    @Test
    @DisplayName("중복 ID를 제거하고 여러 파일을 조회한다")
    void findAllByIdIn_success() {
        // given
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        given(binaryContentRepository.findAllById(List.of(id1, id2)))
                .willReturn(List.of(createBinaryContent(id1), createBinaryContent(id2)));

        // when
        List<BinaryContentDto> result = binaryContentService.findAllByIdIn(List.of(id1, id2, id1));

        // then
        assertThat(result).extracting(BinaryContentDto::id).containsExactly(id1, id2);
    }

    @Test
    @DisplayName("일부 파일이 없으면 다건 조회에 실패한다")
    void findAllByIdIn_fail_partiallyMissing() {
        // given
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        given(binaryContentRepository.findAllById(List.of(id1, id2)))
                .willReturn(List.of(createBinaryContent(id1)));

        // when & then
        assertThatThrownBy(() -> binaryContentService.findAllByIdIn(List.of(id1, id2)))
                .isInstanceOf(BinaryContentNotFoundException.class);
    }

    @Test
    @DisplayName("파일을 삭제하면 사용자의 프로필 참조도 해제한다")
    void delete_success() {
        // given
        UUID id = UUID.randomUUID();
        BinaryContent binaryContent = createBinaryContent(id);
        User user = new User("kim", "kim@test.com", "password123");
        user.setProfile(binaryContent);

        given(binaryContentRepository.findById(id)).willReturn(Optional.of(binaryContent));
        given(userRepository.findByProfileId(id)).willReturn(Optional.of(user));

        // when
        binaryContentService.delete(id);

        // then
        assertThat(user.getProfile()).isNull();
        then(binaryContentRepository).should().delete(binaryContent);
    }

    @Test
    @DisplayName("존재하지 않는 파일 삭제에 실패한다")
    void delete_fail_notFound() {
        // given
        UUID id = UUID.randomUUID();
        given(binaryContentRepository.findById(id)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> binaryContentService.delete(id))
                .isInstanceOf(BinaryContentNotFoundException.class);

        then(binaryContentRepository).should(never()).delete(any(BinaryContent.class));
    }

    private BinaryContent createBinaryContent(UUID id) {
        BinaryContent binaryContent = new BinaryContent("cat.jpg", 4L, "image/jpeg");
        ReflectionTestUtils.setField(binaryContent, "id", id);
        return binaryContent;
    }
}