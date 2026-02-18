package com.productivity.agent.service;

import com.productivity.agent.model.User;
import com.productivity.agent.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Optional;

@Service
public class AuthService {

    private static final String OTP_CHARS = "0123456789";
    private static final int OTP_LENGTH = 6;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OtpStore otpStore;
    private final EmailService emailService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, OtpStore otpStore, EmailService emailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.otpStore = otpStore;
        this.emailService = emailService;
    }

    @Transactional
    public String register(String email, String password) {
        String normalized = email.trim().toLowerCase();
        if (normalized.isBlank() || password == null || password.length() < 6) {
            throw new IllegalArgumentException("Email and password (min 6 characters) required");
        }
        if (userRepository.existsByEmailIgnoreCase(normalized)) {
            throw new IllegalArgumentException("Email already registered");
        }
        User user = new User();
        user.setEmail(normalized);
        user.setPasswordHash(passwordEncoder.encode(password));
        user = userRepository.save(user);
        return jwtService.createToken(user.getEmail(), user.getId());
    }

    public String login(String email, String password) {
        String normalized = email.trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalized)
            .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new IllegalArgumentException("Use OTP login or set a password in settings");
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        return jwtService.createToken(user.getEmail(), user.getId());
    }

    public void requestOtp(String email) {
        String normalized = email.trim().toLowerCase();
        if (normalized.isBlank()) throw new IllegalArgumentException("Email required");
        String code = generateOtp();
        otpStore.save(normalized, code);
        emailService.sendOtp(normalized, code);
    }

    public String verifyOtp(String email, String code) {
        String normalized = email.trim().toLowerCase();
        if (normalized.isBlank() || code == null || code.trim().isBlank()) {
            throw new IllegalArgumentException("Email and code required");
        }
        String stored = otpStore.getAndDelete(normalized);
        if (stored == null || !stored.equals(code.trim())) {
            throw new IllegalArgumentException("Invalid or expired code");
        }
        User user = userRepository.findByEmailIgnoreCase(normalized)
            .orElseGet(() -> {
                User u = new User();
                u.setEmail(normalized);
                return userRepository.save(u);
            });
        return jwtService.createToken(user.getEmail(), user.getId());
    }

    public Optional<User> findUserById(Long id) {
        return userRepository.findById(id);
    }

    public Optional<User> findUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email != null ? email.trim().toLowerCase() : "");
    }

    private static String generateOtp() {
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder(OTP_LENGTH);
        for (int i = 0; i < OTP_LENGTH; i++) {
            sb.append(OTP_CHARS.charAt(r.nextInt(OTP_CHARS.length())));
        }
        return sb.toString();
    }
}
