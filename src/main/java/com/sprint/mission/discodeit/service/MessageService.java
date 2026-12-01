package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.MessageDto;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MessageService {
    private final MessageRepository repository;
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final ReadStatusRepository readStatusRepository;
    private final BinaryContentService binaryContentService;
    private final MessageMapper mapper;
    private final PageResponseMapper pageResponseMapper;

    @Transactional(readOnly = true)
    public PageResponse<MessageDto> findAllByChannelId(UUID channelId, int page) {
        if (!channelRepository.existsById(channelId)) {
            throw new ResourceNotFoundException("채널을 찾을 수 없습니다.");
        }
        if (page < 0) throw new IllegalArgumentException("페이지 번호는 0 이상이어야 합니다.");
        Slice<Message> slice = repository.findByChannel_Id(channelId,
                PageRequest.of(page, 50, Sort.by(Sort.Direction.DESC, "createdAt")));
        return pageResponseMapper.fromSlice(slice, mapper::toDto);
    }

    @Transactional
    public MessageDto create(MessageCreateRequest request, List<MultipartFile> attachments) {
        if (request == null || request.channelId() == null || request.authorId() == null) {
            throw new IllegalArgumentException("작성자 또는 채널 ID가 필요합니다.");
        }
        List<MultipartFile> validFiles = attachments == null ? List.of() : attachments.stream()
                .filter(file -> file != null && !file.isEmpty()).toList();
        String content = request.content() == null ? "" : request.content();
        if (content.isBlank() && validFiles.isEmpty()) {
            throw new IllegalArgumentException("메시지 내용 또는 첨부파일이 필요합니다.");
        }
        Channel channel = channelRepository.findById(request.channelId()).orElseThrow(() ->
                new ResourceNotFoundException("채널을 찾을 수 없습니다."));
        User author = userRepository.findById(request.authorId()).orElseThrow(() ->
                new ResourceNotFoundException("작성자를 찾을 수 없습니다."));
        if (channel.getType() == ChannelType.PRIVATE
                && !readStatusRepository.existsByUser_IdAndChannel_Id(author.getId(), channel.getId())) {
            throw new IllegalArgumentException("비공개 채널에 참여한 사용자만 메시지를 작성할 수 있습니다.");
        }
        Message message = new Message(content, channel, author);
        for (MultipartFile upload : validFiles) {
            message.addAttachment(binaryContentService.save(upload));
        }
        return mapper.toDto(repository.save(message));
    }

    @Transactional
    public MessageDto update(UUID id, MessageUpdateRequest request) {
        if (request == null) throw new IllegalArgumentException("수정 내용이 없습니다.");
        Message message = repository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("메시지를 찾을 수 없습니다."));
        String content = request.newContent() == null ? "" : request.newContent();
        if (content.isBlank() && message.getAttachments().isEmpty()) {
            throw new IllegalArgumentException("메시지 내용 또는 첨부파일이 필요합니다.");
        }
        message.update(content);
        return mapper.toDto(message);
    }

    @Transactional
    public void delete(UUID id) {
        Message message = repository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("메시지를 찾을 수 없습니다."));
        repository.delete(message);
    }
}
