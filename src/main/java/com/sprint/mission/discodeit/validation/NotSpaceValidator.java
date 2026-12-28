package com.sprint.mission.discodeit.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class NotSpaceValidator implements ConstraintValidator<NotSpace, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) return true; // 필수 여부는 @NotNull이 검사
        if (value.isEmpty()) return false;

        return value.chars().noneMatch(Character::isWhitespace);
    }
}
