package com.sprint.mission.discodeit.controller;

import jakarta.servlet.http.Part;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class MultipartJsonReader {

    private final JsonMapper jsonMapper;
    private final Validator validator;

    public <T> T readAndValidate(Part jsonPart, Class<T> type) throws IOException, BindException {
        T request;
        try (var input = jsonPart.getInputStream()) {
            request = jsonMapper.readValue(input, type);
        } catch (JacksonException exception) {
            throw new IllegalArgumentException("요청 파트의 JSON 형식을 확인해주세요.");
        }
        if (request == null) {
            throw new IllegalArgumentException("요청 파트는 JSON 객체여야 합니다.");
        }

        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            var errors = new BindException(request, jsonPart.getName());
            for (var violation : violations) {
                errors.rejectValue(violation.getPropertyPath().toString(), "multipart.invalid",
                        violation.getMessage());
            }
            throw errors;
        }
        return request;
    }
}
