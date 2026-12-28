package com.sprint.mission.discodeit.dto;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;
import java.util.UUID;

public record MessageCursor(
        Instant createdAt,
        UUID id
) {

    public MessageCursor {
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(id, "id");
    }

    public String encode() {
        String value = createdAt + "|" + id;

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        value.getBytes(StandardCharsets.UTF_8)
                );
    }

    public static MessageCursor decode(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return null;
        }

        try {
            String value = new String(
                    Base64.getUrlDecoder().decode(encoded),
                    StandardCharsets.UTF_8
            );

            int separator = value.indexOf('|');

            if (separator <= 0
                    || separator == value.length() - 1
                    || value.indexOf('|', separator + 1) != -1) {
                throw new IllegalArgumentException();
            }

            Instant createdAt = Instant.parse(
                    value.substring(0, separator)
            );

            UUID id = UUID.fromString(
                    value.substring(separator + 1)
            );

            return new MessageCursor(createdAt, id);

        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "잘못된 메시지 커서 형식입니다.",
                    exception
            );
        }
    }
}