/* UserController.java
   Author: Aimee Paulus (222814969)
   Date: 25 May 2025
*/

package za.ac.cput.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import za.ac.cput.domain.User;
import za.ac.cput.domain.Contact;
import za.ac.cput.service.IUserService;
import za.ac.cput.security.JwtUtil;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
public class UserController {
  

    private final IUserService userService;
    private final JwtUtil jwtUtil;

    public UserController(IUserService userService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/create")
    public ResponseEntity<?> createUser(@Valid @RequestBody UserContactDTO dto) {
        Contact contact = dto.toContact();
        // Duplicate emails break login later (findByContactEmail would match several rows).
        if (contact != null && contact.getEmail() != null
                && !userService.findByEmail(contact.getEmail()).isEmpty()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("email", "Email already registered"));
        }
        // Enforce public-created users to have CUSTOMER role only
        String role = "CUSTOMER";
        User user = new User.UserBuilder()
            .setUserFirstName(dto.userFirstName)
            .setUserLastName(dto.userLastName)
            .setRole(role)
            .setContact(contact)
            .build();
        return ResponseEntity.ok(userService.create(user));
    }

    @GetMapping("/{userId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<User> getUser(@PathVariable Long userId) {
        if (!isSelfOrAdmin(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        User user = userService.read(userId);
        return (user != null) ? ResponseEntity.ok(user) : ResponseEntity.notFound().build();
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<User>> getAllUsers() {
        // Return all users except administrative accounts
        List<User> all = userService.findAll();
        List<User> nonAdmin = all.stream()
                .filter(u -> u.getRole() == null || !u.getRole().equalsIgnoreCase("ADMIN"))
                .collect(Collectors.toList());
        return ResponseEntity.ok(nonAdmin);
    }

    @PutMapping("/update")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> updateUser(@Valid @RequestBody UserContactDTO dto) {
        // update must include an existing user id
        if (dto.userId == null) {
            return ResponseEntity.badRequest().build();
        }
        if (!isSelfOrAdmin(dto.userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Contact contact = dto.toContact();
        User user = new User.UserBuilder()
                .setUserId(dto.userId)
                .setUserFirstName(dto.userFirstName)
                .setUserLastName(dto.userLastName)
                // Role is never changed through this endpoint (null = keep existing role).
                // Previously this forced "CUSTOMER", which demoted admins who edited their profile.
                .setRole(null)
                .setContact(contact)
                .build();
        User existing = userService.read(dto.userId);
        if (existing == null) {
            return ResponseEntity.notFound().build();
        }
        if (contact != null && contact.getEmail() != null && existing.getContact() != null
                && !contact.getEmail().equalsIgnoreCase(existing.getContact().getEmail())
                && !userService.findByEmail(contact.getEmail()).isEmpty()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("userEmail", "Email already registered"));
        }
        // The builder defaults active=true; keep the stored value so an update never reactivates an account.
        user.setActive(existing.isActive());
        return ResponseEntity.ok(userService.update(user));
    }

    @DeleteMapping("/delete/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable Long userId) {
        boolean deleted = userService.delete(userId);
        return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginDTO loginDTO) {
        User user = userService.login(loginDTO.email, loginDTO.password);
        if (user == null) {
            return ResponseEntity.status(401).build();
        }
        String role = user.getRole();
        // Use overload that embeds role into token
        String token = jwtUtil.generateToken(user.getContact().getEmail(), role != null ? role : "CUSTOMER");
        return ResponseEntity.ok(new AuthResponse(user, token));
    }

      @PutMapping("/deactivate/{userId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> deactivateAccount(@PathVariable Long userId) {
        if (!isSelfOrAdmin(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        User user = userService.read(userId);
        if (user == null) return ResponseEntity.notFound().build();
        user.setActive(false);
        userService.update(user);
        return ResponseEntity.ok("Account deactivated");
    }

    @PutMapping("/reactivate/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> reactivateAccount(@PathVariable Long userId) {
        User user = userService.read(userId);
        if (user == null) return ResponseEntity.notFound().build();
        user.setActive(true);
        userService.update(user);
        return ResponseEntity.ok("Account reactivated");
    }

    /** True when the caller is the given user or an admin. */
    private boolean isSelfOrAdmin(Long userId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (admin) return true;
        User target = userService.read(userId);
        return target != null && target.getContact() != null
                && auth.getName().equalsIgnoreCase(target.getContact().getEmail());
    }

    // Validation error handler to return readable messages
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Map<String, String> handleValidationExceptions(
            MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        return errors;
    }
}
