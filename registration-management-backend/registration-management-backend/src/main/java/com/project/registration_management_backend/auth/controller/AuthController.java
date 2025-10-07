package com.project.registration_management_backend.auth.controller;

import com.project.registration_management_backend.auth.dto.LoginRequest;
import com.project.registration_management_backend.auth.dto.LoginResponse;
import com.project.registration_management_backend.auth.dto.RefreshTokenRequest;
import com.project.registration_management_backend.auth.entity.RefreshToken;
import com.project.registration_management_backend.auth.service.JwtService;
import com.project.registration_management_backend.auth.service.RefreshTokenService;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200", allowCredentials = "true")
public class AuthController {
    
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    
    @Value("${DEV_ADMIN_EMAIL:admin@example.com}")
    private String devAdminEmail;
    
    @Value("${DEV_ADMIN_PASSWORD:admin123}")
    private String devAdminPassword;
    
    // In-memory user store (for development only)
    private Map<String, String> users = new HashMap<>();
    
    @PostConstruct
    public void init() {
        // Initialize with dev admin user
        users.put(devAdminEmail, passwordEncoder.encode(devAdminPassword));
    }
    
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest, HttpServletResponse response) {
        String email = loginRequest.getEmail();
        String password = loginRequest.getPassword();
        
        // Check if user exists and password matches
        if (!users.containsKey(email) || !passwordEncoder.matches(password, users.get(email))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid email or password"));
        }
        
        // Generate tokens
        String accessToken = jwtService.generateToken(email);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(email);
        
        // Set refresh token as httpOnly cookie for better security
        Cookie cookie = new Cookie("refreshToken", refreshToken.getToken());
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // Set to true in production with HTTPS
        cookie.setPath("/api/v1/auth");
        cookie.setMaxAge(7 * 24 * 60 * 60); // 7 days
        response.addCookie(cookie);
        
        LoginResponse loginResponse = LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .expiresIn(jwtService.getJwtExpiration())
                .build();
        
        return ResponseEntity.ok(loginResponse);
    }
    
    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody RefreshTokenRequest request, HttpServletResponse response) {
        String requestRefreshToken = request.getRefreshToken();
        
        return refreshTokenService.findByToken(requestRefreshToken)
                .filter(refreshTokenService::verifyExpiration)
                .<ResponseEntity<?>>map(refreshToken -> {
                    String userId = refreshToken.getUserId();
                    
                    // Rotate refresh token
                    RefreshToken newRefreshToken = refreshTokenService.rotateRefreshToken(refreshToken);
                    
                    // Generate new access token
                    String accessToken = jwtService.generateToken(userId);
                    
                    // Set new refresh token as cookie
                    Cookie cookie = new Cookie("refreshToken", newRefreshToken.getToken());
                    cookie.setHttpOnly(true);
                    cookie.setSecure(false); // Set to true in production
                    cookie.setPath("/api/v1/auth");
                    cookie.setMaxAge(7 * 24 * 60 * 60); // 7 days
                    response.addCookie(cookie);
                    
                    LoginResponse loginResponse = LoginResponse.builder()
                            .accessToken(accessToken)
                            .refreshToken(newRefreshToken.getToken())
                            .expiresIn(jwtService.getJwtExpiration())
                            .build();
                    
                    return ResponseEntity.ok(loginResponse);
                })
                .orElseGet(() -> {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(Map.of("error", "Refresh token is invalid or expired"));
                });
    }
    
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@CookieValue(value = "refreshToken", required = false) String refreshToken,
                                  HttpServletResponse response) {
        if (refreshToken != null) {
            refreshTokenService.findByToken(refreshToken)
                    .ifPresent(token -> refreshTokenService.deleteByUserId(token.getUserId()));
        }
        
        // Clear the refresh token cookie
        Cookie cookie = new Cookie("refreshToken", null);
        cookie.setHttpOnly(true);
        cookie.setPath("/api/v1/auth");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
        
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }
}
