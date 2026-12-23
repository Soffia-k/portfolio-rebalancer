package kovalenko.portfoliorebalancer.service;

import kovalenko.portfoliorebalancer.domain.AppUser;
import kovalenko.portfoliorebalancer.dto.RegisterRequest;
import kovalenko.portfoliorebalancer.dto.UserResponse;
import kovalenko.portfoliorebalancer.exception.BusinessRuleException;
import kovalenko.portfoliorebalancer.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new BusinessRuleException("User with email " + email + " already exists");
        }
        AppUser saved = users.save(
                new AppUser(email, passwordEncoder.encode(request.password()), AppUser.Role.USER));
        log.info("User {} registered", saved.getId());
        return new UserResponse(saved.getId(), saved.getEmail(), saved.getRole());
    }

    public static String normalizeEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
