package io.github.raaviarora.documentqa.conversation;

import io.github.raaviarora.documentqa.common.dto.PageResponse;
import io.github.raaviarora.documentqa.conversation.dto.ConversationResponse;
import io.github.raaviarora.documentqa.conversation.dto.CreateConversationRequest;
import io.github.raaviarora.documentqa.message.dto.MessageResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @PostMapping("/documents/{documentId}/conversations")
    public ConversationResponse createConversation(
            @PathVariable UUID documentId,
            @Valid @RequestBody(required = false)CreateConversationRequest request
            ){
        String title = request == null ? null : request.title();

        return conversationService.createConversation(documentId, title);
    }

    @GetMapping("/documents/{documentId}/conversations")
    public PageResponse<ConversationResponse> getConversations(
            @PathVariable UUID documentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ){
        return conversationService.getConversations(documentId, page, size);
    }

    @GetMapping("/conversations/{conversationId}")
    public ConversationResponse getConversation(
            @PathVariable UUID conversationId
    ){
        return conversationService.getConversation(conversationId);
    }

    @GetMapping("/conversations/{conversationId}/messages")
    public PageResponse<MessageResponse> getMessages(
            @PathVariable UUID conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ){
        return conversationService.getMessages(conversationId, page, size);
    }
}
