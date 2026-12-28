package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import com.sprint.mission.discodeit.repository.UserRepository;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.Named;

import java.util.UUID;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface BinaryContentMapper {
    BinaryContentDto toDto(BinaryContent content);

    BinaryContentDto toDto(BinaryContentMetadata metadata);

    BinaryContentDto toDto(UUID id, String fileName, Long size, String contentType);

    @Named("summaryProfile")
    default BinaryContentDto toProfile(UserRepository.UserSummary user) {
        UUID profileId = user.getProfileId();
        return profileId == null ? null : toDto(profileId, user.getFileName(), user.getSize(), user.getContentType());
    }
}
