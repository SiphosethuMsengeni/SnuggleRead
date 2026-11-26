package za.ac.cput.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import za.ac.cput.domain.Contact;
import za.ac.cput.domain.User;
import za.ac.cput.repository.IUserRepository;
import za.ac.cput.security.JwtUtil;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final IUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(AuthenticationManager authenticationManager, JwtUtil jwtUtil,
                          IUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, Object> body) {
        // Expecting body to provide contact and user details
        @SuppressWarnings("unchecked")
        Map<String, Object> contactMap = (Map<String, Object>) body.get("contact");
        if (contactMap == null) {
            return ResponseEntity.badRequest().body("Contact information is required");
        }
        String email = (String) contactMap.getOrDefault("email", "");
        if (userRepository.findByContactEmail(email).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Email already registered");
        }
        String phone = (String) contactMap.getOrDefault("phoneNumber", "");
        String address = (String) contactMap.getOrDefault("address", "");
        String rawPassword = (String) contactMap.getOrDefault("password", "");
        Contact contact = new Contact(email, phone, address, passwordEncoder.encode(rawPassword));

        User user = new User.UserBuilder()
                .setUserFirstName((String) body.getOrDefault("userFirstName", ""))
                .setUserLastName((String) body.getOrDefault("userLastName", ""))
                // Never trust a client-supplied role: public registration only creates customers.
                .setRole("CUSTOMER")
                .setContact(contact)
                .build();

        userRepository.save(user);
        return ResponseEntity.ok("User registered successfully");
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String password = body.get("password");

        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, password));
        } catch (AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        User user = userRepository.findByContactEmail(email).orElse(null);
        if (user == null || !user.isActive()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String role = user.getRole() != null ? user.getRole() : "CUSTOMER";
        String token = jwtUtil.generateToken(email, role);
        // Return the user as well as the token so the frontend knows the role (admin login needs it).
        return ResponseEntity.ok(new AuthResponse(user, token));
    }
}
