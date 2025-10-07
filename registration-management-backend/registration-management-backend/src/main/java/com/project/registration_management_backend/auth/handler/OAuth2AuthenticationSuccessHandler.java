package com.project.registration_management_backend.auth.handler;

import com.project.registration_management_backend.auth.service.JwtService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtService jwtService;
    
    @Value("${app.oauth2.redirect-uri:http://localhost:4200/auth/callback}")
    private String redirectUri;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        
        if (authentication instanceof OAuth2AuthenticationToken) {
            OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
            OAuth2User oAuth2User = oauthToken.getPrincipal();
            
            // Extract user information
            Map<String, Object> attributes = oAuth2User.getAttributes();
            String provider = oauthToken.getAuthorizedClientRegistrationId();
            
            String email = extractEmail(attributes, provider);
            String name = extractName(attributes, provider);
            String providerId = extractProviderId(attributes, provider);
            
            log.info("OAuth2 login successful for user: {} via {}", email, provider);
            
            // Create or update user in database
            // UserEntity user = userService.processOAuthPostLogin(email, name, provider, providerId);
            
            // Generate JWT token
            String accessToken = jwtService.generateToken(email);
            String refreshToken = jwtService.generateRefreshToken(email);
            
            // Build redirect URL with tokens
            String targetUrl = UriComponentsBuilder.fromUriString(redirectUri)
                .queryParam("access_token", accessToken)
                .queryParam("refresh_token", refreshToken)
                .queryParam("provider", provider)
                .build().toUriString();
            
            getRedirectStrategy().sendRedirect(request, response, targetUrl);
        }
    }
    
    private String extractEmail(Map<String, Object> attributes, String provider) {
        if ("google".equals(provider)) {
            return (String) attributes.get("email");
        } else if ("microsoft".equals(provider)) {
            return (String) attributes.get("mail");
        }
        return null;
    }
    
    private String extractName(Map<String, Object> attributes, String provider) {
        if ("google".equals(provider)) {
            return (String) attributes.get("name");
        } else if ("microsoft".equals(provider)) {
            return (String) attributes.get("displayName");
        }
        return null;
    }
    
    private String extractProviderId(Map<String, Object> attributes, String provider) {
        if ("google".equals(provider)) {
            return (String) attributes.get("sub");
        } else if ("microsoft".equals(provider)) {
            return (String) attributes.get("id");
        }
        return null;
    }
}
