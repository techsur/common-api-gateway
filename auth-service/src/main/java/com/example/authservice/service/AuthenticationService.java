package com.example.authservice.service;

import com.example.authservice.exception.InvalidCredentialsException;
import com.example.authservice.model.LoginRequest;
import com.example.authservice.model.LoginResponse;
import com.example.authservice.model.PlatformUser;
import com.example.authservice.model.TokenValidationRequest;
import com.example.authservice.model.TokenValidationResponse;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private final JwtTokenService jwtTokenService;
    private final Map<String, PlatformUser> users = Map.of(
            "admin", new PlatformUser("admin", "admin123!", List.of("ADMIN", "USER")),
            "user", new PlatformUser("user", "user123!", List.of("USER")));

    public AuthenticationService(JwtTokenService jwtTokenService) {
        this.jwtTokenService = jwtTokenService;
    }

    public LoginResponse login(LoginRequest request) {
        PlatformUser user = users.get(request.username());
        if (user == null || !user.password().equals(request.password())) {
            throw new InvalidCredentialsException("Invalid username or password.");
        }
        return jwtTokenService.createToken(user);
    }

    public TokenValidationResponse validate(TokenValidationRequest request) {
        return jwtTokenService.validateToken(request.token());
    }
}
