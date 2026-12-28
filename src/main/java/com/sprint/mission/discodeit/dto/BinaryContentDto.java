package com.sprint.mission.discodeit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@NoArgsConstructor
@Getter
@Setter
public class BinaryContentDto {

    @AllArgsConstructor
    @Getter
    public static class Request {
        @NotBlank
        @Size(max = 255)
        private String filename;
        @NotBlank
        @Size(max = 100)
        private String contentType;
        @NotNull
        private byte[] bytes;
        @NotNull
        private Long size;
    }

    @AllArgsConstructor
    @Getter
    public static class Response {
        private UUID id;
        private String fileName;
        private Long size;
        private String contentType;
    }
}
