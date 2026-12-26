package com.sprint.mission.discodeit.service.basic;

import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

@Component
public class AccountPasswords {
    private static final String ENCODER_ID = "pbkdf2@SpringSecurity_v5_8";

    private final PasswordEncoder encoder = new DelegatingPasswordEncoder(
            ENCODER_ID, Map.of(ENCODER_ID, Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8()));

    public String encode(String password) {
        return encoder.encode(password);
    }

    boolean isLegacy(String storedPassword) {
        return !storedPassword.startsWith("{");
    }

    boolean matches(String password, String storedPassword) {
        if (isLegacy(storedPassword)) {
            return MessageDigest.isEqual(
                    storedPassword.getBytes(StandardCharsets.UTF_8),
                    password.getBytes(StandardCharsets.UTF_8));
        }
        try {
            return encoder.matches(password, storedPassword);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
