package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BinaryContentCreateRequest(
    @NotBlank(message = "파일 이름은 필수입니다.")
    String fileName,
    @NotBlank(message = "파일 형식은 필수입니다.")
    String contentType,
    @NotNull(message = "파일 내용은 필수입니다.")
    @Size(min = 1, message = "빈 파일은 업로드할 수 없습니다.")
    byte[] bytes
) {

}
