package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.MessagePart;
import com.sprint.mission.discodeit.dto.request.RegistrationPart;
import com.sprint.mission.discodeit.dto.request.UpdatePart;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.AbstractHttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Set;

public final class MultipartJsonPartConverter extends AbstractHttpMessageConverter<Object> {

    private static final Set<Class<?>> SUPPORTED_TYPES =
            Set.of(MessagePart.class, RegistrationPart.class, UpdatePart.class);

    private final JsonMapper jsonMapper;

    public MultipartJsonPartConverter(JsonMapper jsonMapper) {
        super(MediaType.TEXT_PLAIN, MediaType.APPLICATION_OCTET_STREAM);
        this.jsonMapper = jsonMapper;
    }

    @Override
    protected boolean supports(Class<?> type) {
        return SUPPORTED_TYPES.contains(type);
    }

    @Override
    protected Object readInternal(Class<?> type, HttpInputMessage input) throws IOException {
        try {
            return jsonMapper.readValue(input.getBody(), type);
        } catch (JacksonException exception) {
            throw new HttpMessageNotReadableException(
                    "Could not read multipart JSON", exception, input);
        }
    }

    @Override
    public boolean canWrite(Class<?> type, MediaType mediaType) {
        return false;
    }

    @Override
    protected void writeInternal(Object value, HttpOutputMessage output) {
        throw new UnsupportedOperationException();
    }
}
