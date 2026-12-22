package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exceptions.DuplicateResourceException;
import com.sprint.mission.discodeit.exceptions.FileProcessingException;
import com.sprint.mission.discodeit.exceptions.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.dto.request.users.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.users.UserUpdateRequest;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service // 해당 클래스를 Spring의 Service 계층 Bean으로 등록하여, Spring IoC 컨테이너가 관리하도록 한다.
@RequiredArgsConstructor // final 필드와 @NonNull 필드를 매개변수로 받는 생성자를 Lombok이 자동으로 생성하도록 한다.
public class BasicUserService implements UserService {

    // 사용자 및 바이너리 콘텐츠를 관리하는 Repository
    private final UserRepository userRepository;
    private final BinaryContentRepository binaryContentRepository;

    // 비밀번호 암호화 및 검증을 위한 객체
    private final PasswordEncoder passwordEncoder;

    // 사용자 정보의 DTO 변환을 담당하는 Mapper
    private final UserMapper userMapper;

    // 실제 바이너리 데이터의 저장 및 로드를 담당하는 Storage
    private final BinaryContentStorage binaryContentStorage;

    // 사용자 및 프로필 생성 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public UserDto createUser(UserCreateRequest request, MultipartFile profile) {

        // 1. 사용자 이름 중복 검사
        if (userRepository.existsByUsername(request.username())) {
            log.debug("사용자 생성 거절: 사용자 이름 중복");
            throw new DuplicateResourceException("중복된 이름입니다.");
        }

        // 2. 이메일 중복 검사
        if (userRepository.existsByEmail(request.email())) {
            log.debug("사용자 생성 거절: 이메일 중복");
            throw new DuplicateResourceException("중복된 이메일입니다.");
        }

        // 3. 프로필 이미지가 전달된 경우
        // 메타 정보와 실제 바이너리 데이터를 각각 저장한다.
        BinaryContent profileContent = null;

        if (profile != null && !profile.isEmpty()) {
            try {
                profileContent = createBinaryContent(profile);
            } catch (FileProcessingException e) {
                log.error("사용자 생성 중 프로필 이미지 읽기 실패", e);
                throw e;
            }
        }

        // 4. 비밀번호를 BCrypt 방식으로 암호화하고 사용자 생성
        String encodedPassword = passwordEncoder.encode(request.password());

        // 5. 사용자 객체를 생성한다.
        // User 생성자 내부에서 UserStatus 객체도 함께 생성된다.
        User user = new User(
                request.username(),
                request.email(),
                encodedPassword,
                profileContent
        );

        // 6. 사용자를 저장한다.
        // 영속성 전이를 통해 UserStatus도 함께 저장된다.
        User savedUser = userRepository.save(user);

        // 7. Mapper를 통해 저장된 사용자 정보를 DTO로 변환하여 반환한다.
        UserDto result = userMapper.toDto(savedUser);
        log.info("사용자 생성 처리 완료: userId={}", result.id());
        return result;
    }

    // 프로필 이미지의 메타 정보와 실제 바이너리 데이터를 각각 저장한다.
    private BinaryContent createBinaryContent(MultipartFile file) {

        try {
            // 1. 프로필 이미지의 실제 바이너리 데이터를 읽는다.
            byte[] bytes = file.getBytes();

            // 2. 파일의 메타 정보만 가진 BinaryContent 엔티티를 생성한다.
            BinaryContent binaryContent = new BinaryContent(
                    file.getOriginalFilename(),
                    file.getContentType(),
                    file.getSize()
            );

            // 3. 프로필 이미지의 메타 정보를 데이터베이스에 저장한다.
            BinaryContent savedBinaryContent =
                    binaryContentRepository.save(binaryContent);

            // 4. 저장된 BinaryContent의 ID를 키로 사용하여
            // 실제 바이너리 데이터를 별도의 저장소에 저장한다.
            binaryContentStorage.put(
                    savedBinaryContent.getId(),
                    bytes
            );

            // 5. 저장된 BinaryContent 엔티티를 반환한다.
            return savedBinaryContent;

        } catch (IOException ioException) {
            throw new FileProcessingException(
                    "프로필 파일을 읽을 수 없습니다.",
                    ioException
            );
        }
    }

    // 조회 전용 트랜잭션에서 사용자 및 연관 객체를 조회한다.
    @Transactional(readOnly = true)
    @Override
    public UserDto readUser(UUID id) {

        // 1. 사용자 조회
        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("유저를 찾을 수 없습니다."));

        // 2. Mapper를 통해 사용자 및 연관 객체의 정보를 DTO로 변환한다.
        return userMapper.toDto(user);
    }

    // 조회 전용 트랜잭션에서 전체 사용자를 조회한다.
    @Transactional(readOnly = true)
    @Override
    public List<UserDto> readAllUser() {

        // Fetch Join을 통해 전체 사용자와 프로필 및 사용자 상태를 함께 조회한다.
        // N+1 문제를 방지하고 조회한 엔티티를 DTO 목록으로 변환한다.
        return userRepository.findAllWithProfileAndStatus()
                .stream()
                .map(userMapper::toDto)
                .toList();
    }

    // 사용자 정보 수정 및 프로필 교체를 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public UserDto updateUser(UUID userId,
                              UserUpdateRequest request,
                              MultipartFile profile) {

        // 1. 수정 대상 사용자 조회
        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> {
                    log.debug("사용자 수정 거절: 찾을 수 없는 사용자");
                    return new ResourceNotFoundException("유저를 찾을 수 없습니다.");
                });

        // 전달되지 않은 항목은 기존 값을 유지한다.
        String username = request.newUsername() != null
                ? request.newUsername() : targetUser.getUsername();

        String email = request.newEmail() != null
                ? request.newEmail() : targetUser.getEmail();

        // 2. 사용자 이름 중복 검사 (본인 제외)
        if (userRepository.existsByUsernameAndIdNot(username, userId)) {
            log.debug("사용자 수정 거절: 사용자 이름 중복");
            throw new DuplicateResourceException("중복된 사용자 이름입니다.");
        }

        // 3. 이메일 중복 검사 (본인 제외)
        if (userRepository.existsByEmailAndIdNot(email, userId)) {
            log.debug("사용자 수정 거절: 이메일 중복");
            throw new DuplicateResourceException("중복된 이메일입니다.");
        }

        // 새 비밀번호가 전달된 경우 암호화하고,
        // 전달되지 않은 경우 기존 비밀번호를 유지한다.
        String password = request.newPassword() != null
                ? passwordEncoder.encode(request.newPassword())
                : targetUser.getPassword();

        // 4. 영속 상태의 사용자 객체를 직접 수정한다.
        targetUser.changeName(username);
        targetUser.changeEmail(email);
        targetUser.changePassword(password);

        // 5. 새 프로필 이미지가 전달된 경우 기존 프로필을 교체한다.
        if (profile != null && !profile.isEmpty()) {

            // 기존 프로필 이미지 객체를 확인한다.
            BinaryContent oldProfile = targetUser.getProfile();

            // 새로운 프로필 이미지의 메타 정보와 실제 데이터를 저장한다.
            BinaryContent newProfile;
            try {
                newProfile = createBinaryContent(profile);
            } catch (FileProcessingException e) {
                log.error("사용자 수정 중 프로필 이미지 읽기 실패: userId={}", userId, e);
                throw e;
            }

            // 사용자 객체의 프로필 참조를 변경한다.
            targetUser.changeProfile(newProfile);

            // 기존 프로필 이미지가 존재하면 메타 정보를 삭제한다.
            if (oldProfile != null) {

                // 기존 프로필을 삭제하기 전에 변경된 외래 키를 DB에 반영한다.
                userRepository.flush();

                binaryContentRepository.delete(oldProfile);
            }
        }

        // 6. 영속 상태의 엔티티이므로 별도의 save()를 호출하지 않는다.
        // 변경 감지를 통해 수정 사항이 데이터베이스에 반영된다.

        // 7. Mapper를 통해 수정된 사용자 정보를 DTO로 변환하여 반환한다.
        UserDto result = userMapper.toDto(targetUser);
        log.info("사용자 수정 처리 완료: userId={}", userId);
        return result;
    }

    // 사용자 및 관련 데이터의 삭제 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public void deleteUser(UUID id) {

        // 1. 삭제 대상 사용자를 조회한다.
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.debug("사용자 삭제 거절: 찾을 수 없는 사용자");
                    return new ResourceNotFoundException("유저를 찾을 수 없습니다.");
                });

        // 2. 삭제 전에 프로필 이미지 객체를 확인한다.
        BinaryContent profile = user.getProfile();

        // 3. 사용자 정보를 삭제한다.
        // UserStatus는 JPA 영속성 전이를 통해 함께 삭제된다.
        // ReadStatus는 DB의 ON DELETE CASCADE를 통해 함께 삭제된다.
        // 기존 메시지는 유지되며 author_id만 NULL로 변경된다.
        userRepository.delete(user);

        // 4. 프로필 이미지가 존재하면 메타 정보를 별도로 삭제한다.
        // 트랜잭션 커밋 이후 EntityListener를 통해 실제 파일도 삭제된다.
        if (profile != null) {

            // 사용자 삭제를 먼저 데이터베이스에 반영한다.
            userRepository.flush();

            binaryContentRepository.delete(profile);
        }

        log.info("사용자 삭제 처리 완료: userId={}", id);
    }
}
