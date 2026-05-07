package cl.unab.backend.controller;

import cl.unab.backend.dto.AuthRequest;
import cl.unab.backend.dto.AuthResponse;
import cl.unab.backend.dto.RegisterRequest;
import cl.unab.backend.entity.User;
import cl.unab.backend.repository.UserRepository;
import cl.unab.backend.security.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req) {

        if (userRepository.existsByEmail(req.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        User user = User.builder()
                .email(req.getEmail())
                .password(passwordEncoder.encode(req.getPassword()))
                .role(req.getRole() == null ? "ROLE_USER" : req.getRole())
                .enabled(Boolean.TRUE.equals(req.getEnabled()))
                .build();

        userRepository.save(user);

        // token con claim role (opcional)
        String token = jwtService.generateToken(user, Map.of("role", user.getRole()));
        return ResponseEntity.ok(new AuthResponse(token));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest req) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getEmail(), req.getPassword())
        );

        User user = userRepository.findByEmail(req.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String token = jwtService.generateToken(user, Map.of("role", user.getRole()));
        return ResponseEntity.ok(new AuthResponse(token));
    }
}