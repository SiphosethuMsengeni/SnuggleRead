package za.ac.cput.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import za.ac.cput.domain.Contact;
import za.ac.cput.repository.IContactRepository;
import za.ac.cput.service.IContactService;

import java.util.List;
import java.util.Optional;

@Service
public class ContactServiceImpl implements IContactService {
    @Autowired
    private IContactRepository contactRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public Contact create(Contact contact) {
        if (contact.getPassword() != null) {
            contact.setPassword(passwordEncoder.encode(contact.getPassword()));
        }
        return contactRepository.save(contact);
    }

    @Override
    public Optional<Contact> read(Long contactId) {
        return contactRepository.findById(contactId);
    }

    @Override
    public Contact update(Contact contact) {
        if (contact.getContactId() != null) {
            Optional<Contact> existingOpt = contactRepository.findById(contact.getContactId());
            if (existingOpt.isPresent()) {
                Contact existing = existingOpt.get();
                String incomingPassword = contact.getPassword();
                String existingPassword = existing.getPassword();
                // Only encode if password is changed (not already encoded)
                if (incomingPassword != null && !incomingPassword.equals(existingPassword)) {
                    contact.setPassword(passwordEncoder.encode(incomingPassword));
                } else {
                    contact.setPassword(existingPassword);
                }
            } else if (contact.getPassword() != null) {
                contact.setPassword(passwordEncoder.encode(contact.getPassword()));
            }
        } else if (contact.getPassword() != null) {
            contact.setPassword(passwordEncoder.encode(contact.getPassword()));
        }
        return contactRepository.save(contact);
    }

    @Override
    public boolean delete(Long contactId) {
        if (contactRepository.existsById(contactId)) {
            contactRepository.deleteById(contactId);
            return true;
        }
        return false;
    }

    @Override
    public List<Contact> getAll() {
        return contactRepository.findAll();
    }
}

