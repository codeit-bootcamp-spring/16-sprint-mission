package com.sprint.mission.discodeit.controller.validator;

import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;

// 페이지네이션 요청 파라미터의 유효성 검사를 담당한다.
@Component
public class PageParameterValidator {

    // Pageable의 자동 보정으로 잘못된 요청값이 허용되는 것을 방지한다.
    public void validatePageParameters(HttpServletRequest request) {

        String page = request.getParameter("page");
        String size = request.getParameter("size");

        // 페이지 번호가 전달된 경우 유효성을 검사한다.
        if (page != null && !page.isBlank()) {

            if (Integer.parseInt(page) < 0) {
                throw new IllegalArgumentException(
                        "페이지 번호는 0 이상이어야 합니다.");
            }
        }

        // 페이지 크기가 전달된 경우 기존 1~100개 제한을 적용한다.
        if (size != null && !size.isBlank()) {

            int requestedSize = Integer.parseInt(size);

            if (requestedSize < 1 || requestedSize > 100) {
                throw new IllegalArgumentException(
                        "메시지 조회 크기는 1 이상 100 이하여야 합니다.");
            }
        }
    }
}
