/*
 UserService.java
 Service class for User
 Author: Musa Banathi Nkosi (221744517)
*/

package za.ac.cput.service.impl;

import org.springframework.stereotype.Service;
import za.ac.cput.domain.Contact;
import za.ac.cput.domain.User;
import za.ac.cput.repository.IUserRepository;
import za.ac.cput.service.IContactService;
import za.ac.cput.service.IUserService;

import java.util.List;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
public class UserService implements IUserService {

    private final IUserRepository repository;
    private final IContactService contactService;
    private final PasswordEncoder passwordEncoder;

    public UserService(IUserRepository repository, IContactService contactService, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.contactService = contactService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public User create(User user) {
        Contact contact = user.getContact();
        if (contact != null) {
            contact = contactService.create(contact);
            user = new User.UserBuilder()
                    .setUserId(user.getUserId())
                    .setUserFirstName(user.getUserFirstName())
                    .setUserLastName(user.getUserLastName())
                    .setRole(user.getRole())
                    .setContact(contact)
                    .build();
        }
        return repository.save(user);
    }

    @Override
    public User read(Long id) {
        return repository.findById(id).orElse(null);
    }

    @Override
    public User update(User user) {
        User existingUser = repository.findById(user.getUserId()).orElse(null);
        if (existingUser == null) {
            return null;
        }
        // Only update fields that are present (non-null/non-empty)
        if (user.getUserFirstName() != null && !user.getUserFirstName().isEmpty()) {
            existingUser.setUserFirstName(user.getUserFirstName());
        }
        if (user.getUserLastName() != null && !user.getUserLastName().isEmpty()) {
            existingUser.setUserLastName(user.getUserLastName());
        }
        if (user.getRole() != null && !user.getRole().isEmpty()) {
            existingUser.setRole(user.getRole());
        }
        // Only update active if explicitly set (not null)
        if (user.isActive() != existingUser.isActive()) {
            existingUser.setActive(user.isActive());
        }
        Contact incomingContact = user.getContact();
        Contact currentContact = existingUser.getContact();
        if (incomingContact != null) {
            if (currentContact == null) {
                // No existing contact, create new
                existingUser.setContact(contactService.create(incomingContact));
            } else {
                // Use builder to update only changed fields
                Contact.Builder builder = new Contact.Builder()
                    .setContactId(currentContact.getContactId())
                    .setEmail((incomingContact.getEmail() != null && !incomingContact.getEmail().isEmpty()) ? incomingContact.getEmail() : currentContact.getEmail())
                    .setPhoneNumber((incomingContact.getPhoneNumber() != null && !incomingContact.getPhoneNumber().isEmpty()) ? incomingContact.getPhoneNumber() : currentContact.getPhoneNumber())
                    .setAddress((incomingContact.getAddress() != null && !incomingContact.getAddress().isEmpty()) ? incomingContact.getAddress() : currentContact.getAddress())
                    .setPassword((incomingContact.getPassword() != null && !incomingContact.getPassword().isEmpty()) ? incomingContact.getPassword() : currentContact.getPassword());
                Contact updatedContact = builder.build();
                existingUser.setContact(contactService.update(updatedContact));
            }
        }
        return repository.save(existingUser);
    }

    @Override
    public boolean delete(Long id) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            return true;
        }
        return false;
    }

    @Override
    public List<User> findAll() {
        return repository.findAll();
    }

    @Override
    public User login(String email, String password) {
        Optional<User> optionalUser = repository.findByContactEmail(email);
        if (optionalUser.isPresent()) {
            User user = optionalUser.get();
            if (!user.isActive()) {
                return null;
            }
            Contact contact = user.getContact();
            if (contact != null && contact.getPassword() != null && passwordEncoder.matches(password, contact.getPassword())) {
                return user;
            }
        }
        return null;
    }

    @Override
    public List<User> findByPhoneNumber(String userPhoneNumber) {
        return repository.findByContactPhoneNumber(userPhoneNumber);
    }

    @Override
    public List<User> findById(Long userId) {
        return repository.findAll().stream()
            .filter(u -> u.getUserId().equals(userId))
            .toList();
    }

    @Override
    public List<User> findByFirstName(String userFirstname) {
        return List.of();
    }

    @Override
    public List<User> findByLastName(String userLastname) {
        return List.of();
    }

    @Override
    public List<User> findByEmail(String userEmail) {
        Optional<User> user = repository.findByContactEmail(userEmail);
        return user.map(List::of).orElse(List.of());
    }
}
