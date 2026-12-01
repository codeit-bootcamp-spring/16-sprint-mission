package com.sprint.mission.discodeit.dto;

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
        private String filename;
        private String contentType;
        private byte[] bytes;
        private Long size;
    }

    @AllArgsConstructor
    @Getter
    public static class Response {
        private UUID id;
        private String fileName;
        private Long size;
        private String contentType;
        private byte[] bytes;
    }
}
