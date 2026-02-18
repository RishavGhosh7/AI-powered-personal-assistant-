package com.productivity.agent.controller;

import com.productivity.agent.dto.AuthRequest;
import com.productivity.agent.dto.AuthResponse;
import com.productivity.agent.model.User;
import com.productivity.agent.model.UserPreferences;
import com.productivity.agent.repository.UserPreferencesRepository;
import com.productivity.agent.service.AuthService;
import com.productivity.agent.service.EmailService;
import com.productivity.agent.service.GoogleOAuth2Service;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Value("${app.base-url:http://localhost:5173}")
    private String frontendBaseUrl;

    private final AuthService authService;
    private final EmailService emailService;
    private final GoogleOAuth2Service googleOAuth2Service;
    private final UserPreferencesRepository userPreferencesRepository;

    public AuthController(AuthService authService, EmailService emailService,
                          GoogleOAuth2Service googleOAuth2Service,
                          UserPreferencesRepository userPreferencesRepository) {
        this.authService = authService;
        this.emailService = emailService;
        this.googleOAuth2Service = googleOAuth2Service;
        this.userPreferencesRepository = userPreferencesRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody AuthRequest request) {
        String token = authService.register(request.getEmail(), request.getPassword());
        User user = authService.findUserByEmail(request.getEmail()).orElseThrow();
        return ResponseEntity.ok(buildAuthResponse(token, user));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        String token = authService.login(request.getEmail(), request.getPassword());
        User user = authService.findUserByEmail(request.getEmail()).orElseThrow();
        return ResponseEntity.ok(buildAuthResponse(token, user));
    }

    @PostMapping("/otp/request")
    public ResponseEntity<Map<String, String>> requestOtp(@Valid @RequestBody AuthRequest request) {
        authService.requestOtp(request.getEmail());
        if (!emailService.isMailConfigured()) {
            return ResponseEntity.ok(Map.of(
                "message",
                "Email is not configured. Check the server/backend console (terminal) for your one-time code."
            ));
        }
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/otp/verify")
    public ResponseEntity<AuthResponse> verifyOtp(@Valid @RequestBody AuthRequest request) {
        String token = authService.verifyOtp(request.getEmail(), request.getCode());
        User user = authService.findUserByEmail(request.getEmail()).orElseThrow();
        return ResponseEntity.ok(buildAuthResponse(token, user));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(@AuthenticationPrincipal User user) {
        if (user == null) {
            return ResponseEntity.ok(Map.of(
                "authenticated", false,
                "email", "",
                "calendarConnected", false
            ));
        }
        boolean calendarConnected = userPreferencesRepository.findByUserId(user.getId())
            .map(p -> p.getGoogleRefreshToken() != null && !p.getGoogleRefreshToken().isBlank())
            .orElse(false);
        return ResponseEntity.ok(Map.of(
            "authenticated", true,
            "id", user.getId(),
            "email", user.getEmail(),
            "calendarConnected", calendarConnected
        ));
    }

    /** Returns the Google OAuth URL with state=userId so the callback can link calendar to the current user. Requires auth. */
    @GetMapping("/google-url")
    public ResponseEntity<Map<String, String>> googleUrl() {
        org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AuthController.class);
        try {
            if (!googleOAuth2Service.isConfigured()) {
                return ResponseEntity.badRequest().body(Map.of("error", "not_configured", "message", "Google OAuth is not configured on the server"));
            }
            User user = com.productivity.agent.security.CurrentUser.get();
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of("error", "unauthorized", "message", "Please sign in again"));
            }
            Object id = user.getId();
            String state = "u:" + (id != null ? id : "");
            String url = googleOAuth2Service.buildAuthorizationUrl(state);
            if (url == null || url.isBlank()) {
                return ResponseEntity.status(500).body(Map.of("error", "server_error", "message", "Google OAuth URL could not be built"));
            }
            return ResponseEntity.ok(Map.of("url", url));
        } catch (Throwable t) {
            log.warn("Google URL build failed", t);
            String msg = t.getMessage();
            if (msg == null || msg.isBlank()) msg = "Failed to build calendar link";
            return ResponseEntity.status(500).body(Map.of("error", "server_error", "message", msg));
        }
    }

    @GetMapping("/google")
    public ResponseEntity<Void> googleRedirect() {
        if (!googleOAuth2Service.isConfigured()) {
            return ResponseEntity.status(302)
                .header("Location", frontendBaseUrl + "/settings?calendar=not_configured")
                .build();
        }
        User user = com.productivity.agent.security.CurrentUser.get();
        String state = user != null ? ("u:" + user.getId()) : java.util.UUID.randomUUID().toString();
        String url = googleOAuth2Service.buildAuthorizationUrl(state);
        return ResponseEntity.status(302).header("Location", url).build();
    }

    @GetMapping("/google/callback")
    public ResponseEntity<Void> googleCallback(@RequestParam(required = false) String code,
                                               @RequestParam(required = false) String error,
                                               @RequestParam(required = false) String state) {
        if (error != null || code == null || code.isBlank()) {
            return ResponseEntity.status(302).header("Location", frontendBaseUrl + "/settings?calendar=error").build();
        }
        try {
            String refreshToken = googleOAuth2Service.exchangeCodeForRefreshToken(code);
            Long userIdParsed = null;
            if (state != null && state.startsWith("u:")) {
                try {
                    userIdParsed = Long.parseLong(state.substring(2));
                } catch (NumberFormatException ignored) {}
            }
            final Long userId = userIdParsed;
            UserPreferences prefs;
            if (userId != null) {
                prefs = userPreferencesRepository.findByUserId(userId)
                    .orElseGet(() -> {
                        UserPreferences p = new UserPreferences();
                        p.setUserId(userId);
                        return userPreferencesRepository.save(p);
                    });
            } else {
                prefs = userPreferencesRepository.findFirstByOrderByIdAsc()
                    .orElseGet(() -> userPreferencesRepository.save(new UserPreferences()));
            }
            prefs.setGoogleRefreshToken(refreshToken);
            userPreferencesRepository.save(prefs);
            return ResponseEntity.status(302).header("Location", frontendBaseUrl + "/settings?calendar=connected").build();
        } catch (Exception e) {
            return ResponseEntity.status(302).header("Location", frontendBaseUrl + "/settings?calendar=error").build();
        }
    }

    private static AuthResponse buildAuthResponse(String token, User user) {
        AuthResponse.UserDto dto = new AuthResponse.UserDto();
        dto.setId(user.getId());
        dto.setEmail(user.getEmail());
        AuthResponse res = new AuthResponse();
        res.setToken(token);
        res.setUser(dto);
        return res;
    }
}
