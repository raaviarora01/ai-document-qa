package io.github.raaviarora.documentqa.message;

import io.github.raaviarora.documentqa.conversation.Conversation;
import io.github.raaviarora.documentqa.qa.dto.SourceReference;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "messages")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MessageRole role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<SourceReference> sources = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Message(){

    }

    public Message(MessageRole role, String content, List<SourceReference> sources){
        this.role = role;
        this.content = content;
        this.sources = sources == null ? new ArrayList<>() : new ArrayList<>(sources);
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public void assignConversation(Conversation conversation){
        this.conversation = conversation;
    }

    public UUID getId() {
        return id;
    }

    public Conversation getConversation() {
        return conversation;
    }

    public MessageRole getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public List<SourceReference> getSources() {
        return sources;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
