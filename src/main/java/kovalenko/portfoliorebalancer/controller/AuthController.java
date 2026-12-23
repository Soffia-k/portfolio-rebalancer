package kovalenko.portfoliorebalancer.controller;

import jakarta.validation.Valid;
import kovalenko.portfoliorebalancer.config.JwtProperties;
import kovalenko.portfoliorebalancer.dto.LoginRequest;
import kovalenko.portfoliorebalancer.dto.RegisterRequest;
import kovalenko.portfoliorebalancer.dto.TokenResponse;
import kovalenko.portfoliorebalancer.dto.UserResponse;
import kovalenko.portfoliorebalancer.service.AuthService;
import kovalenko.portfoliorebalancer.service.TokenService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final JwtProperties jwtProperties;

    public AuthController(AuthService authService, AuthenticationManager authenticationManager,
                          TokenService tokenService, JwtProperties jwtProperties) {
        this.authService = authService;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.jwtProperties = jwtProperties;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password()));
        return new TokenResponse(tokenService.issue(auth), "Bearer", jwtProperties.ttl().toSeconds());
    }
}
