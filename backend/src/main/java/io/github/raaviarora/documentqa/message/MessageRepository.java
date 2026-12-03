package io.github.raaviarora.documentqa.message;

import io.github.raaviarora.documentqa.conversation.Conversation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {
    Page<Message> findByConversation_Id(UUID documentId, Pageable pageable);
}
