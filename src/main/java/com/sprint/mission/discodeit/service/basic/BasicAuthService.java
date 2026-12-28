package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.dto.AuthLoginRequest;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.AuthService;
import com.sprint.mission.discodeit.service.UserStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
@RequiredArgsConstructor
public class BasicAuthService implements AuthService {

    private final UserRepository userRepository;
    private final UserStatusService userStatusService;
    private final UserMapper userMapper;
    private final AccountPasswords accountPasswords;

    @Override
    public UserDto login(AuthLoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User with username " + request.username() + " not found"
                ));

        String storedPassword = user.getPassword();
        if (!accountPasswords.matches(request.password(), storedPassword)) {
            throw new InvalidInputException("Wrong password");
        }
        if (accountPasswords.isLegacy(storedPassword)) {
            int changed = userRepository.upgradeLegacyPassword(
                    user.getId(), storedPassword, accountPasswords.encode(request.password()));
            if (changed == 0 && userRepository.findStoredPasswordById(user.getId())
                    .filter(password -> accountPasswords.matches(request.password(), password)).isEmpty()) {
                throw new InvalidInputException("Wrong password");
            }
        }

        userStatusService.updateByUserId(user.getId(), Instant.now());

        return userMapper.toDto(user);
    }
}
