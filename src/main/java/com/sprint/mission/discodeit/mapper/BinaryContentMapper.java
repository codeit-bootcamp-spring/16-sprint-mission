package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import com.sprint.mission.discodeit.repository.UserRepository;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.UUID;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface BinaryContentMapper {
    @Mapping(target = "bytes", ignore = true)
    BinaryContentDto toDto(BinaryContent content);

    @Mapping(target = "bytes", ignore = true)
    BinaryContentDto toDto(BinaryContentMetadata metadata);

    @Mapping(target = "bytes", ignore = true)
    BinaryContentDto toDto(UUID id, String fileName, Long size, String contentType);

    @Named("summaryProfile")
    default BinaryContentDto toProfile(UserRepository.UserSummary user) {
        UUID profileId = user.getProfileId();
        return profileId == null ? null : toDto(profileId, user.getFileName(), user.getSize(), user.getContentType());
    }
}
