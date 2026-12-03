package io.github.raaviarora.documentqa.conversation;

import io.github.raaviarora.documentqa.conversation.dto.ConversationResponse;
import io.github.raaviarora.documentqa.message.Message;
import io.github.raaviarora.documentqa.message.dto.MessageResponse;
import org.springframework.stereotype.Component;

@Component
public class ConversationMapper {

    public ConversationResponse toResponse(Conversation conversation){
        return new ConversationResponse(
                conversation.getId(),
                conversation.getDocument().getId(),
                conversation.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }

    public MessageResponse toResponse(Message message){
        return  new MessageResponse(
                message.getId(),
                message.getConversation().getId(),
                message.getRole(),
                message.getContent(),
                message.getSources(),
                message.getCreatedAt()
        );
    }
}
