package io.github.raaviarora.documentqa.conversation;

import io.github.raaviarora.documentqa.common.dto.PageResponse;
import io.github.raaviarora.documentqa.conversation.dto.ConversationResponse;
import io.github.raaviarora.documentqa.document.entity.Document;
import io.github.raaviarora.documentqa.document.service.DocumentAccessService;
import io.github.raaviarora.documentqa.message.Message;
import io.github.raaviarora.documentqa.message.MessageRepository;
import io.github.raaviarora.documentqa.message.dto.MessageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ConversationService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ConversationRepository conversationRepository;
    private final ConversationMapper conversationMapper;
    private final MessageRepository messageRepository;
    private final DocumentAccessService documentAccessService;

    public ConversationService(ConversationRepository conversationRepository, ConversationMapper conversationMapper, MessageRepository messageRepository, DocumentAccessService documentAccessService) {
        this.conversationRepository = conversationRepository;
        this.conversationMapper = conversationMapper;
        this.messageRepository = messageRepository;
        this.documentAccessService = documentAccessService;
    }

    @Transactional
    public ConversationResponse createConversation(UUID documentId, String title){
        Document document = documentAccessService.requireReadyDocument(documentId);

        String conversationTitle = title == null ? "New conversation" : title.trim();

        if(conversationTitle.length() > 200){
            throw new IllegalArgumentException("Conversation title must not exceed 200 characters");
        }

        Conversation conversation = new Conversation(document, conversationTitle);

        return conversationMapper.toResponse(conversationRepository.save(conversation));
    }

    @Transactional(readOnly = true)
    public PageResponse<ConversationResponse> getConversations(UUID documentId, int page, int size){
        validatePagination(page, size);

        documentAccessService.requireReadyDocument(documentId);

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "updatedAt")
                        .and(Sort.by(Sort.Direction.ASC, "id"))
                );

        Page<Conversation> conversations = conversationRepository.findByDocument_Id(documentId, pageable);

        return PageResponse.from(conversations.map(conversationMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public ConversationResponse getConversation(UUID conversationId){
        return conversationMapper.toResponse(findConversation(conversationId));
    }

    @Transactional(readOnly = true)
    public PageResponse<MessageResponse> getMessages(UUID conversationId, int page, int size){
        validatePagination(page, size);

        findConversation(conversationId);

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.ASC, "id"))
        );

        Page<Message> messages = messageRepository.findByConversation_Id(conversationId, pageable);

        return PageResponse.from(messages.map(conversationMapper::toResponse));
    }

    private void validatePagination(int page, int size) {
        if(page < 0){
            throw new IllegalArgumentException("Page number must not be negative");
        }

        if(size < 1 || size > MAX_PAGE_SIZE){
            throw new IllegalArgumentException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
    }

    private Conversation findConversation(UUID conversationId){
        return conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Conversation not found: " + conversationId
                )
        );
    }
}
