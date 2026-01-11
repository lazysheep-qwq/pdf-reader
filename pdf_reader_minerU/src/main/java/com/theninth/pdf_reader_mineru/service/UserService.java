package com.theninth.pdf_reader_mineru.service;

import com.theninth.pdf_reader_mineru.entity.User;
import com.theninth.pdf_reader_mineru.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository repo, PasswordEncoder encoder){
        this.userRepository = repo;
        this.passwordEncoder = encoder;
    }

    public User register(String username, String rawPassword) {
        User u = new User();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(rawPassword));
        return userRepository.save(u);
    }
}
