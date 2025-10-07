package com.project.registration_management_backend.auth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class CaptchaService {

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    // Track failed attempts per IP
    private final Map<String, AttemptCounter> attemptCache = new ConcurrentHashMap<>();
    
    @Value("${recaptcha.secret:}")
    private String recaptchaSecret;
    
    @Value("${recaptcha.site-key:}")
    private String recaptchaSiteKey;
    
    @Value("${recaptcha.verify-url:https://www.google.com/recaptcha/api/siteverify}")
    private String recaptchaVerifyUrl;
    
    @Value("${captcha.threshold:0.5}")
    private double scoreThreshold;
    
    @Value("${captcha.max-attempts:3}")
    private int maxAttempts;
    
    @Value("${captcha.lockout-duration:15}")
    private int lockoutDurationMinutes;

    /**
     * Verify Google reCAPTCHA v3 response
     */
    public boolean verifyCaptcha(String token, String ipAddress) {
        // Check if IP is locked out
        if (isIpLockedOut(ipAddress)) {
            log.warn("IP {} is locked out from too many failed attempts", ipAddress);
            return false;
        }
        
        try {
            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("secret", recaptchaSecret);
            params.add("response", token);
            params.add("remoteip", ipAddress);
            
            ResponseEntity<String> response = restTemplate.postForEntity(
                recaptchaVerifyUrl,
                params,
                String.class
            );
            
            Map<String, Object> result = objectMapper.readValue(response.getBody(), HashMap.class);
            
            boolean success = (Boolean) result.get("success");
            Double score = (Double) result.get("score");
            
            if (success && score != null && score >= scoreThreshold) {
                // Reset attempts on successful verification
                resetAttempts(ipAddress);
                log.info("CAPTCHA verified successfully for IP {} with score {}", ipAddress, score);
                return true;
            } else {
                // Track failed attempt
                trackFailedAttempt(ipAddress);
                log.warn("CAPTCHA verification failed for IP {}. Success: {}, Score: {}", 
                         ipAddress, success, score);
                return false;
            }
            
        } catch (Exception e) {
            log.error("Error verifying CAPTCHA: {}", e.getMessage());
            trackFailedAttempt(ipAddress);
            return false;
        }
    }
    
    /**
     * Intelligent CAPTCHA - Determine if CAPTCHA should be shown
     */
    public boolean shouldShowCaptcha(String ipAddress, String userAgent) {
        // Always show CAPTCHA if:
        // 1. IP has failed attempts
        if (hasFailedAttempts(ipAddress)) {
            return true;
        }
        
        // 2. Suspicious user agent patterns
        if (isSuspiciousUserAgent(userAgent)) {
            return true;
        }
        
        // 3. High request rate from IP (implement rate limiting)
        if (hasHighRequestRate(ipAddress)) {
            return true;
        }
        
        // Don't show CAPTCHA for normal users on first attempt
        return false;
    }
    
    /**
     * Get CAPTCHA site key for frontend
     */
    public String getSiteKey() {
        return recaptchaSiteKey;
    }
    
    private boolean isIpLockedOut(String ipAddress) {
        AttemptCounter counter = attemptCache.get(ipAddress);
        if (counter == null) {
            return false;
        }
        
        // Check if lockout period has expired
        if (counter.isLockedOut() && 
            counter.getLockedOutUntil().isBefore(LocalDateTime.now())) {
            // Lockout expired, reset
            attemptCache.remove(ipAddress);
            return false;
        }
        
        return counter.isLockedOut();
    }
    
    private void trackFailedAttempt(String ipAddress) {
        AttemptCounter counter = attemptCache.computeIfAbsent(
            ipAddress, 
            k -> new AttemptCounter()
        );
        
        counter.increment();
        
        if (counter.getAttempts() >= maxAttempts) {
            counter.lockOut(lockoutDurationMinutes);
            log.warn("IP {} locked out for {} minutes after {} failed attempts", 
                     ipAddress, lockoutDurationMinutes, maxAttempts);
        }
    }
    
    private void resetAttempts(String ipAddress) {
        attemptCache.remove(ipAddress);
    }
    
    private boolean hasFailedAttempts(String ipAddress) {
        AttemptCounter counter = attemptCache.get(ipAddress);
        return counter != null && counter.getAttempts() > 0;
    }
    
    private boolean isSuspiciousUserAgent(String userAgent) {
        if (userAgent == null || userAgent.isEmpty()) {
            return true;
        }
        
        // Check for bot patterns
        String lowerUserAgent = userAgent.toLowerCase();
        String[] botPatterns = {
            "bot", "crawler", "spider", "scraper", "curl", "wget",
            "python", "java", "ruby", "perl", "php"
        };
        
        for (String pattern : botPatterns) {
            if (lowerUserAgent.contains(pattern)) {
                return true;
            }
        }
        
        return false;
    }
    
    private boolean hasHighRequestRate(String ipAddress) {
        // Implement rate limiting logic
        // For now, return false
        return false;
    }
    
    /**
     * Helper class to track failed attempts
     */
    private static class AttemptCounter {
        private int attempts = 0;
        private boolean lockedOut = false;
        private LocalDateTime lockedOutUntil;
        
        public void increment() {
            attempts++;
        }
        
        public void lockOut(int minutes) {
            lockedOut = true;
            lockedOutUntil = LocalDateTime.now().plusMinutes(minutes);
        }
        
        public int getAttempts() {
            return attempts;
        }
        
        public boolean isLockedOut() {
            return lockedOut;
        }
        
        public LocalDateTime getLockedOutUntil() {
            return lockedOutUntil;
        }
    }
}
