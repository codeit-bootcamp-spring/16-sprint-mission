package com.sprint.mission.discodeit.validation;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.exception.ErrorCode;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentException;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContentValidatorTest {

    private final ContentValidator contentValidator =
            new ContentValidator(Validation.buildDefaultValidatorFactory().getValidator());

    @Test
    void 정상_파일이면_DTO로_변환한다() throws IOException {
        BinaryContentDto.Request request = contentValidator.validate(
                new MockMultipartFile("profile", "a.txt", "text/plain", new byte[]{1, 2}));

        assertThat(request.getFilename()).isEqualTo("a.txt");
        assertThat(request.getContentType()).isEqualTo("text/plain");
        assertThat(request.getBytes()).containsExactly(1, 2);
        assertThat(request.getSize()).isEqualTo(2);
    }

    @Test
    void 잘못된_파일이면_필드별_메시지를_담아_예외를_던진다() {
        assertThatThrownBy(() -> contentValidator.validate(
                new MockMultipartFile("profile", " ", null, new byte[]{1})))
                .isInstanceOfSatisfying(BinaryContentException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_REQUEST);
                    assertThat(e.getDetails()).containsOnlyKeys("filename", "contentType");
                });
    }
}
