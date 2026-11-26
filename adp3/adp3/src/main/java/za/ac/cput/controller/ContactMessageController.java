package za.ac.cput.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import za.ac.cput.domain.ContactMessage;
import za.ac.cput.repository.IContactMessageRepository;

import java.util.List;
import java.util.Map;

/** Public contact form / newsletter sign-up. Anyone may POST; only admins may read. */
@RestController
@RequestMapping("/api/messages")
public class ContactMessageController {

    private final IContactMessageRepository repository;

    public ContactMessageController(IContactMessageRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Map<String, String> body) {
        String email = body.getOrDefault("email", "").trim();
        String message = body.getOrDefault("message", "").trim();
        String name = body.getOrDefault("name", "").trim();
        if (email.isEmpty() || !email.contains("@") || message.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "A valid email and a message are required"));
        }
        if (message.length() > 2000) message = message.substring(0, 2000);
        ContactMessage saved = repository.save(new ContactMessage(name, email, message));
        return ResponseEntity.ok(Map.of("messageId", saved.getMessageId()));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<ContactMessage> getAll() {
        return repository.findAll();
    }
}
