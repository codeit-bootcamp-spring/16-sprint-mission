package com.sprint.mission.discodeit.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Constraint(validatedBy = NotSpaceValidator.class)
public @interface NotSpace {
    String message() default "공백을 포함해서는 안됩니다.";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
