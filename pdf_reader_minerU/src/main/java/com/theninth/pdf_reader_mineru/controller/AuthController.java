package com.theninth.pdf_reader_mineru.controller;

import com.theninth.pdf_reader_mineru.dto.AuthRequest;
import com.theninth.pdf_reader_mineru.dto.AuthResponse;
import com.theninth.pdf_reader_mineru.entity.User;
import com.theninth.pdf_reader_mineru.repository.UserRepository;
import com.theninth.pdf_reader_mineru.security.JwtUtil;
import com.theninth.pdf_reader_mineru.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository userRepository;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(UserRepository userRepository, UserService userService,
                          PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthRequest r){
        if (userRepository.existsByUsername(r.getUsername())) {
            return ResponseEntity.badRequest().body("用户名已存在");
        }
        User saved = userService.register(r.getUsername(), r.getPassword());
        String token = jwtUtil.generateToken(saved.getUsername(), saved.getUid());
        return ResponseEntity.ok(new AuthResponse(token, saved.getUid(), saved.getUsername()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest r){
        Optional<User> opt = userRepository.findByUsername(r.getUsername());
        if (opt.isEmpty()) {
            return ResponseEntity.status(401).body("用户名或密码错误");
        }
        User u = opt.get();
        if (!passwordEncoder.matches(r.getPassword(), u.getPassword())) {
            return ResponseEntity.status(401).body("用户名或密码错误");
        }
        String token = jwtUtil.generateToken(u.getUsername(), u.getUid());
        return ResponseEntity.ok(new AuthResponse(token, u.getUid(), u.getUsername()));
    }
}
