package com.sprint.mission.discodeit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.List;

public record PageableRequest(
        @NotNull
        @PositiveOrZero
        int page,

        @NotNull
        @Positive
        int size,

        @Schema(
                description = "정렬 기준 (속성,[asc/desc])",
                example = "[\"createdAt,desc\"]"
        )
        @NotEmpty
        List<@NotNull String> sort
) {
}
