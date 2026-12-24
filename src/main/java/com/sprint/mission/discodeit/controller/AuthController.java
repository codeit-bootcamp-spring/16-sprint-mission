package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.annotation.swagger.auth.AuthLoginDocs;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.request.auth.LoginRequest;
import com.sprint.mission.discodeit.service.AuthService;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid; // DTO의 유효성 검사를 실행하도록 지정
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Auth API")
public class AuthController {

    // 사용자 로그인을 처리하는 Service
    private final AuthService authService;

    @AuthLoginDocs
    @RequestMapping(value = "/login", method = RequestMethod.POST)
    public UserDto postLogin(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
