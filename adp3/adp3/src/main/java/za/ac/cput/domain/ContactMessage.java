package za.ac.cput.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** A message sent through the public Contact page or the footer newsletter form. */
@Entity
@Table(name = "contact_messages")
public class ContactMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long messageId;
    private String name;
    private String email;
    @Column(length = 2000)
    private String message;
    private LocalDateTime createdAt;

    protected ContactMessage() {}

    public ContactMessage(String name, String email, String message) {
        this.name = name;
        this.email = email;
        this.message = message;
        this.createdAt = LocalDateTime.now();
    }

    public Long getMessageId() { return messageId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getMessage() { return message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
